package com.newgen.tsqlanalyzer.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.newgen.tsqlanalyzer.model.ExecutionEstimate;
import com.newgen.tsqlanalyzer.model.ExecutionEstimate.LatencyTier;
import com.newgen.tsqlanalyzer.model.SqlIssue;

public final class QueryCostEstimator {

	public ExecutionEstimate estimate(AnalysisContext context, List<SqlIssue> issues) {
		if (context == null) {
			return new ExecutionEstimate(LatencyTier.FAST, "~1ms @10K | ~10ms @100K", 1, 10, 80, 400, "O(log N)",
					Collections.<String>emptyList(), "Optimal query structure", 200);
		}

		List<SqlToken> tokens = context.getTokens();
		int joinCount = 0;
		int subqueryCount = 0;
		int formatFunctionCount = 0;
		int scalarFunctionCount = 0;
		int printCount = 0;
		boolean hasSortOrWindowing = false;
		boolean hasLeadingWildcard = false;
		boolean missingNoLock = false;
		boolean selectStar = false;

		Set<String> joinedTables = new HashSet<String>();

		int parenDepth = 0;
		boolean inCteDefinition = false;

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			if ("(".equals(upper)) {
				parenDepth++;
			} else if (")".equals(upper)) {
				parenDepth = Math.max(0, parenDepth - 1);
				if (parenDepth == 0) {
					inCteDefinition = false;
				}
			}

			if ("WITH".equals(upper) && i + 2 < tokens.size() && "AS".equals(tokens.get(i + 2).upper())) {
				inCteDefinition = true;
			}

			if ("JOIN".equals(upper)) {
				joinCount++;
				if (i + 1 < tokens.size()) {
					joinedTables.add(tokens.get(i + 1).getText());
				}
			} else if ("FROM".equals(upper) && i + 1 < tokens.size()) {
				joinedTables.add(tokens.get(i + 1).getText());
			}

			// A subquery is a nested SELECT inside parentheses (and not a top-level statement or CTE)
			if ("SELECT".equals(upper) && parenDepth > 0 && !inCteDefinition) {
				subqueryCount++;
			}

			if ("PRINT".equals(upper)) {
				printCount++;
			}

			if ("ROW_NUMBER".equals(upper) || "RANK".equals(upper) || "DENSE_RANK".equals(upper)
					|| "PARTITION".equals(upper) || ("ORDER".equals(upper) && i + 1 < tokens.size() && "BY".equals(tokens.get(i + 1).upper()))
					|| ("GROUP".equals(upper) && i + 1 < tokens.size() && "BY".equals(tokens.get(i + 1).upper()))) {
				hasSortOrWindowing = true;
			}

			if ("FORMAT".equals(upper) && i + 1 < tokens.size() && "(".equals(tokens.get(i + 1).getText())) {
				formatFunctionCount++;
			} else if (("CONVERT".equals(upper) || "CAST".equals(upper) || "SUBSTRING".equals(upper)
					|| "CHARINDEX".equals(upper) || "TRIM".equals(upper) || "LTRIM".equals(upper)
					|| "RTRIM".equals(upper) || "IIF".equals(upper) || "CONCAT".equals(upper))
					&& i + 1 < tokens.size() && "(".equals(tokens.get(i + 1).getText())) {
				scalarFunctionCount++;
			}
		}

		if (issues != null) {
			for (SqlIssue issue : issues) {
				if ("TSA-REL-002".equals(issue.getRuleId())) {
					missingNoLock = true;
				} else if ("TSA-PERF-001".equals(issue.getRuleId())) {
					hasLeadingWildcard = true;
				} else if ("TSA-PERF-003".equals(issue.getRuleId())) {
					selectStar = true;
				}
			}
		}

		// -------------------------------------------------------------
		// Base latency calculations across volume tiers (in ms)
		// -------------------------------------------------------------
		double ms10k = 2.0;
		double ms100k = 12.0;
		double ms1m = 85.0;
		double ms10m = 420.0;

		List<String> bottlenecks = new ArrayList<String>();

		// Joins cost
		if (joinCount > 0) {
			ms10k += joinCount * 1.5;
			ms100k += joinCount * 8.0;
			ms1m += joinCount * 65.0;
			ms10m += joinCount * 450.0;
			bottlenecks.add(joinCount + " Table JOIN(s) detected across tables (" + String.join(", ", joinedTables) + ")");
		}

		// Correlated subqueries
		if (subqueryCount > 0) {
			ms10k += subqueryCount * 3.0;
			ms100k += subqueryCount * 22.0;
			ms1m += subqueryCount * 220.0;
			ms10m += subqueryCount * 1800.0;
			bottlenecks.add(subqueryCount + " Subquery/Scalar SELECT(s) executed per result row");
		}

		// PRINT statements overhead
		if (printCount > 0) {
			ms10k += printCount * 0.5;
			ms100k += printCount * 4.0;
			ms1m += printCount * 30.0;
			ms10m += printCount * 200.0;
			bottlenecks.add(printCount + " debug PRINT statement(s) detected (causes network protocol chatter and slows down batch execution)");
		}

		// Sorting / Window functions
		if (hasSortOrWindowing) {
			ms10k += 2.5;
			ms100k += 18.0;
			ms1m += 160.0;
			ms10m += 1200.0;
			bottlenecks.add("ORDER BY / ROW_NUMBER() OVER (...) requires memory sort/partition operation");
		}

		// FORMAT() overhead
		if (formatFunctionCount > 0) {
			ms10k += formatFunctionCount * 1.0;
			ms100k += formatFunctionCount * 6.0;
			ms1m += formatFunctionCount * 45.0;
			ms10m += formatFunctionCount * 320.0;
			bottlenecks.add(formatFunctionCount + "x FORMAT() function calls in SELECT list (high CPU cost in SQL Server)");
		}

		// Other scalar functions
		if (scalarFunctionCount > 0) {
			ms10k += scalarFunctionCount * 0.2;
			ms100k += scalarFunctionCount * 1.2;
			ms1m += scalarFunctionCount * 8.0;
			ms10m += scalarFunctionCount * 50.0;
		}

		// Table Scan / Leading wildcard penalty
		if (hasLeadingWildcard) {
			ms10k += 10.0;
			ms100k += 95.0;
			ms1m += 900.0;
			ms10m += 7500.0;
			bottlenecks.add("Leading wildcard '%...%' disables index seeks and forces a full clustered index/table scan");
		}

		// Missing NOLOCK lock contention penalty (+35% lock-wait latency under concurrent traffic)
		if (missingNoLock) {
			ms10k *= 1.35;
			ms100k *= 1.35;
			ms1m *= 1.35;
			ms10m *= 1.35;
			bottlenecks.add("Missing WITH (NOLOCK) increases lock contention and blocking wait times under concurrent load");
		}

		if (selectStar) {
			ms1m += 40.0;
			ms10m += 350.0;
			bottlenecks.add("SELECT * retrieves unneeded columns increasing I/O buffer consumption");
		}

		int final10k = (int) Math.round(ms10k);
		int final100k = (int) Math.round(ms100k);
		int final1m = (int) Math.round(ms1m);
		int final10m = (int) Math.round(ms10m);

		// Calculate optimized potential (assuming NOLOCK added, FORMAT converted, scans indexed)
		double opt10m = 350.0;
		if (joinCount > 0) opt10m += joinCount * 120.0;
		if (hasSortOrWindowing) opt10m += 250.0;
		int finalOpt10m = (int) Math.round(opt10m);

		// Determine Latency Tier
		LatencyTier tier;
		if (final10m < 600) {
			tier = LatencyTier.FAST;
		} else if (final10m < 2500) {
			tier = LatencyTier.MODERATE;
		} else if (final10m < 8000) {
			tier = LatencyTier.SLOW;
		} else {
			tier = LatencyTier.CRITICAL_RISK;
		}

		// Complexity Class
		String complexityClass;
		if (hasLeadingWildcard) {
			complexityClass = "O(N) Full Table Scan";
		} else if (subqueryCount > 0) {
			complexityClass = "O(N · M) Correlated Subquery";
		} else if (hasSortOrWindowing) {
			complexityClass = "O(N log N) Window Sort";
		} else if (joinCount > 1) {
			complexityClass = "O(K · log N) Multi-Table Join";
		} else {
			complexityClass = "O(log N) Indexed Seek";
		}

		// Summary label
		String summaryLabel = formatSummaryLabel(final100k, final1m, final10m);

		// Optimization advice
		int pctSpeedup = Math.max(10, (int) Math.round(((double) (final10m - finalOpt10m) / final10m) * 100));
		String optAdvice = (final10m > finalOpt10m + 100)
				? "Resolving anti-patterns (adding WITH (NOLOCK), eliminating FORMAT/scans) can reduce 10M peak runtime to ~"
				+ formatMs(finalOpt10m) + " (" + pctSpeedup + "% faster)."
				: "Query is well-optimized for high-volume execution.";

		if (bottlenecks.isEmpty()) {
			bottlenecks.add("No significant performance bottlenecks detected; query benefits from direct index seek.");
		}

		return new ExecutionEstimate(tier, summaryLabel, final10k, final100k, final1m, final10m, complexityClass,
				bottlenecks, optAdvice, finalOpt10m);
	}

	private static String formatSummaryLabel(int ms100k, int ms1m, int ms10m) {
		String label100k = formatMs(ms100k);
		String label1m = formatMs(ms1m);
		String label10m = formatMs(ms10m);

		if (ms10m > 4000) {
			return "~" + label100k + " @100K | ~" + label1m + " @1M | ⚠️ " + label10m + " @10M";
		} else if (ms10m > 1500) {
			return "~" + label100k + " @100K | ~" + label1m + " @1M | ⏳ " + label10m + " @10M";
		} else {
			return "~" + label100k + " @100K | ~" + label1m + " @1M | ⚡ " + label10m + " @10M";
		}
	}

	public static String formatMs(int ms) {
		if (ms < 1000) {
			return ms + " ms";
		}
		double sec = ms / 1000.0;
		return String.format(Locale.US, "%.1f s", sec);
	}
}
