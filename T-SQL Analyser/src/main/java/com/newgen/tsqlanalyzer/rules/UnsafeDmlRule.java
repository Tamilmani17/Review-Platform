package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.core.SqlToken;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

final class UnsafeDmlRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor("TSA-REL-001",
			"UPDATE or DELETE may affect every row", Severity.CRITICAL, IssueType.BUG,
			"Destructive DML without a top-level WHERE clause can unintentionally modify an entire table.");

	private static final Set<String> BOUNDARIES = new HashSet<String>(
			Arrays.asList("IF", "ELSE", "END", "BEGIN", "SELECT", "INSERT", "UPDATE", "DELETE", "MERGE", "EXEC",
					"EXECUTE", "RETURN", "THROW", "COMMIT", "ROLLBACK", "PRINT"));

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlToken> tokens = context.getTokens();
		List<SqlIssue> issues = new ArrayList<>();

		for (int index = 0; index < tokens.size(); index++) {
			SqlToken start = tokens.get(index);
			String keyword = start.upper();
			if (!("UPDATE".equals(keyword) || "DELETE".equals(keyword))) {
				continue;
			}
			if ("UPDATE".equals(keyword) && index + 1 < tokens.size()
					&& "STATISTICS".equals(tokens.get(index + 1).upper())) {
				continue;
			}

			ScanResult scan = scanStatement(tokens, index);
			if (!scan.hasWhere()) {
				issues.add(new SqlIssue(DESCRIPTOR.getId(), DESCRIPTOR.getDefaultSeverity(), DESCRIPTOR.getType(),
						DESCRIPTOR.getTitle(),
						keyword + " has no top-level WHERE clause in the detected statement boundary.",
						"Confirm that all rows must be affected. Otherwise add a selective WHERE clause and test the affected-row count inside a transaction.",
						start.getLine(), start.getColumn(), context.snippetForLine(start.getLine())));
			}
		}
		return issues;
	}

	private ScanResult scanStatement(List<SqlToken> tokens, int startIndex) {
		int parentheses = 0;
		int caseDepth = 0;
		int startLine = tokens.get(startIndex).getLine();
		for (int index = startIndex + 1; index < tokens.size(); index++) {
			SqlToken token = tokens.get(index);
			String value = token.upper();

			if ("(".equals(token.getText())) {
				parentheses++;
				continue;
			}
			if (")".equals(token.getText())) {
				parentheses = Math.max(0, parentheses - 1);
				continue;
			}
			if (parentheses == 0 && "CASE".equals(value)) {
				caseDepth++;
				continue;
			}
			if (parentheses == 0 && "END".equals(value) && caseDepth > 0) {
				caseDepth--;
				continue;
			}
			if (parentheses == 0 && "WHERE".equals(value)) {
				return new ScanResult(true);
			}
			if (parentheses == 0 && ";".equals(token.getText())) {
				return new ScanResult(false);
			}
			if (parentheses == 0 && caseDepth == 0 && token.getLine() > startLine && BOUNDARIES.contains(value)) {
				return new ScanResult(false);
			}
		}
		return new ScanResult(false);
	}

	private static class ScanResult {

		private final boolean hasWhere;

		ScanResult(boolean hasWhere) {
			this.hasWhere = hasWhere;
		}

		boolean hasWhere() {
			return hasWhere;
		}
	}
}
