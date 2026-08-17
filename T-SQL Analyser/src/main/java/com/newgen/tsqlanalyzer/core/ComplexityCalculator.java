package com.newgen.tsqlanalyzer.core;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.newgen.tsqlanalyzer.model.ComplexityMetrics;

public final class ComplexityCalculator {

	private static final Set<String> STATEMENT_KEYWORDS = new HashSet<String>(
			Arrays.asList("SELECT", "INSERT", "UPDATE", "DELETE", "MERGE", "EXEC", "EXECUTE"));
	private static final Pattern DYNAMIC_SQL = Pattern
			.compile("(?i)\\b(?:EXEC(?:UTE)?\\s*\\(\\s*@|SP_EXECUTESQL\\s+@)");

	public ComplexityMetrics calculate(AnalysisContext context) {
		List<SqlToken> tokens = context.getTokens();
		int linesOfCode = countLinesOfCode(context.getCodeOnly());
		int statements = 0;
		int decisions = 0;
		int loopCount = 0;
		int currentDepth = 0;
		int maximumDepth = 0;

		for (int index = 0; index < tokens.size(); index++) {
			String keyword = tokens.get(index).upper();
			if (STATEMENT_KEYWORDS.contains(keyword)) {
				if (!("UPDATE".equals(keyword) && nextIs(tokens, index, "STATISTICS"))) {
					statements++;
				}
			}
			if (CONTROL_KEYWORDS.contains(keyword)) {
				decisions++;
			}
			if ("UNION".equals(keyword)) {
				decisions++;
			}
			if ("WHILE".equals(keyword) || "CURSOR".equals(keyword)) {
				loopCount++;
			}
			if ("BEGIN".equals(keyword) && !nextIsAny(tokens, index, "TRAN", "TRANSACTION", "DISTRIBUTED")) {
				currentDepth++;
				maximumDepth = Math.max(maximumDepth, currentDepth);
			} else if ("CASE".equals(keyword)) {
				currentDepth++;
				maximumDepth = Math.max(maximumDepth, currentDepth);
			} else if ("END".equals(keyword) && currentDepth > 0) {
				currentDepth--;
			}
		}

		int dynamicSql = countMatches(DYNAMIC_SQL, context.getCodeOnly());
		int cyclomatic = 1 + decisions;
		int sizePenalty = Math.max(0, (linesOfCode - 100 + 49) / 50);
		int score = cyclomatic + (maximumDepth * 2) + (loopCount * 3) + (dynamicSql * 2) + sizePenalty;

		return new ComplexityMetrics(linesOfCode, statements, cyclomatic, maximumDepth, loopCount, dynamicSql, score,
				risk(score));
	}

	private static int countLinesOfCode(String sql) {
		int count = 0;
		for (String line : sql.split("\\n", -1)) {
			if (!line.isEmpty() && !line.trim().equalsIgnoreCase("GO")) {
				count++;
			}
		}
		return count;
	}

	private static int countMatches(Pattern pattern, String value) {
		int count = 0;
		Matcher matcher = pattern.matcher(value);
		while (matcher.find()) {
			count++;
		}
		return count;
	}

	private static boolean nextIs(List<SqlToken> tokens, int index, String expected) {
		return index + 1 < tokens.size() && expected.equals(tokens.get(index + 1).upper());
	}

	private static boolean nextIsAny(List<SqlToken> tokens, int index, String... expected) {
		if (index + 1 >= tokens.size()) {
			return false;
		}
		String next = tokens.get(index + 1).upper();
		for (String candidate : expected) {
			if (candidate.equals(next)) {
				return true;
			}
		}
		return false;
	}

	private static String risk(int score) {
		if (score <= 10) {
			return "LOW";
		}
		if (score <= 20) {
			return "MEDIUM";
		}
		if (score <= 35) {
			return "HIGH";
		}
		return "VERY_HIGH";
	}

	private static final Set<String> CONTROL_KEYWORDS = new HashSet<String>(Arrays.asList("IF", "WHILE", "WHEN"));
}
