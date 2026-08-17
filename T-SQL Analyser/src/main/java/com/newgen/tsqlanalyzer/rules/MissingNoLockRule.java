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

final class MissingNoLockRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor("TSA-REL-002", "NOLOCK missing", Severity.MAJOR,
			IssueType.RELIABILITY, "SELECT table access without NOLOCK");

	private static final Set<String> SKIP_SCHEMAS = new HashSet<String>(
			Arrays.asList("SYS", "INFORMATION_SCHEMA"));

	private static final Set<String> BUILTIN_TVFS = new HashSet<String>(Arrays.asList(
			"STRING_SPLIT", "OPENJSON", "OPENXML", "OPENQUERY", "OPENROWSET",
			"OPENDATASOURCE", "FREETEXTTABLE", "CONTAINSTABLE", "CHANGETABLE", "NODES"));

	private static final Set<String> STOP_WORDS = new HashSet<String>(Arrays.asList("SELECT", "WHERE", "JOIN", "INNER",
			"LEFT", "RIGHT", "CROSS", "FULL", "OUTER", "GROUP", "ORDER", "UNION", "EXCEPT", "INTERSECT", "HAVING",
			"SET", "INSERT", "UPDATE", "DELETE", "INTO", "VALUES", "ON", "AND", "OR", "WHEN", "THEN", "ELSE", "END",
			"BEGIN", "CASE", "FETCH", "OPEN", "CLOSE", "DEALLOCATE"));

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {

		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();
		Set<String> cteNames = extractCteNames(tokens);

		for (int i = 0; i < tokens.size(); i++) {

			String word = tokens.get(i).upper();

			if (!"FROM".equals(word) && !"JOIN".equals(word)) {
				continue;
			}

			if (i + 1 >= tokens.size()) {
				continue;
			}

			if ("(".equals(tokens.get(i + 1).getText())) {
				continue;
			}

			if ("FROM".equals(word) && isDmlTargetOrCursor(tokens, i)) {
				continue;
			}

			if (shouldSkipTableReference(tokens, i + 1, cteNames)) {
				continue;
			}

			if (hasUncommittedReadHint(tokens, i + 1)) {
				continue;
			}

			SqlToken token = tokens.get(i);

			issues.add(new SqlIssue(DESCRIPTOR.getId(), DESCRIPTOR.getDefaultSeverity(), DESCRIPTOR.getType(),
					DESCRIPTOR.getTitle(), "NOLOCK missing", "Add WITH (NOLOCK) after table name.", token.getLine(),
					token.getColumn(), context.snippetForLine(token.getLine())));
		}

		return issues;
	}

	private boolean shouldSkipTableReference(List<SqlToken> tokens, int tableStart, Set<String> cteNames) {

		SqlToken first = tokens.get(tableStart);

		if (first.getText().startsWith("#")) {
			return true;
		}

		if (first.getKind() == SqlToken.TokenKind.VARIABLE) {
			return true;
		}

		String normFirst = normalizeIdentifier(first.upper());

		if (cteNames.contains(normFirst) || BUILTIN_TVFS.contains(normFirst)) {
			return true;
		}

		// Standalone table-valued function call: FROM FuncName(...)
		if (tableStart + 1 < tokens.size() && "(".equals(tokens.get(tableStart + 1).getText())) {
			return true;
		}

		if (SKIP_SCHEMAS.contains(normFirst)) {
			return true;
		}

		if (tableStart + 2 < tokens.size() && ".".equals(tokens.get(tableStart + 1).getText())) {
			String schema = normFirst;
			if (SKIP_SCHEMAS.contains(schema)) {
				return true;
			}
			String objectName = normalizeIdentifier(tokens.get(tableStart + 2).upper());
			if (cteNames.contains(objectName) || BUILTIN_TVFS.contains(objectName)) {
				return true;
			}
			// Schema-qualified function call: FROM dbo.fn_Name(...)
			if (tableStart + 3 < tokens.size() && "(".equals(tokens.get(tableStart + 3).getText())) {
				return true;
			}
		}

		return false;
	}

	private boolean hasUncommittedReadHint(List<SqlToken> tokens, int tableStart) {

		for (int j = tableStart + 1; j < tokens.size() && j < tableStart + 10; j++) {

			String upper = tokens.get(j).upper();

			if ("NOLOCK".equals(upper) || "READUNCOMMITTED".equals(upper)) {
				return true;
			}

			if (";".equals(tokens.get(j).getText()) || STOP_WORDS.contains(upper)) {
				break;
			}
		}

		return false;
	}

	private static Set<String> extractCteNames(List<SqlToken> tokens) {
		Set<String> ctes = new HashSet<String>();

		for (int i = 0; i < tokens.size(); i++) {
			if (!"WITH".equals(tokens.get(i).upper())) {
				continue;
			}

			// Table hint WITH (NOLOCK) or WITH (...) is not a CTE definition
			if (i + 1 < tokens.size() && "(".equals(tokens.get(i + 1).getText())) {
				continue;
			}

			int curr = i + 1;
			while (curr < tokens.size()) {
				SqlToken cteToken = tokens.get(curr);
				if (cteToken.getKind() != SqlToken.TokenKind.WORD) {
					break;
				}

				String cteName = normalizeIdentifier(cteToken.upper());

				// Advance past optional column definitions: (col1, col2, ...)
				int next = curr + 1;
				if (next < tokens.size() && "(".equals(tokens.get(next).getText())) {
					int parenDepth = 1;
					next++;
					while (next < tokens.size() && parenDepth > 0) {
						if ("(".equals(tokens.get(next).getText())) {
							parenDepth++;
						} else if (")".equals(tokens.get(next).getText())) {
							parenDepth--;
						}
						next++;
					}
				}

				if (next < tokens.size() && "AS".equals(tokens.get(next).upper())) {
					ctes.add(cteName);
					next++;

					// Advance past CTE body: ( SELECT ... )
					if (next < tokens.size() && "(".equals(tokens.get(next).getText())) {
						int parenDepth = 1;
						next++;
						while (next < tokens.size() && parenDepth > 0) {
							if ("(".equals(tokens.get(next).getText())) {
								parenDepth++;
							} else if (")".equals(tokens.get(next).getText())) {
								parenDepth--;
							}
							next++;
						}

						// Check if there is another CTE after comma: , CTE2 AS (...)
						if (next < tokens.size() && ",".equals(tokens.get(next).getText())) {
							curr = next + 1;
							continue;
						}
					}
				}
				break;
			}
		}

		return ctes;
	}

	private static boolean isDmlTargetOrCursor(List<SqlToken> tokens, int fromIndex) {
		int parenDepth = 0;
		for (int k = fromIndex - 1; k >= 0; k--) {
			SqlToken tok = tokens.get(k);
			String text = tok.getText();
			String upper = tok.upper();

			if (")".equals(text)) {
				parenDepth++;
				continue;
			}
			if ("(".equals(text)) {
				if (parenDepth > 0) {
					parenDepth--;
				} else {
					break;
				}
				continue;
			}

			if (parenDepth > 0) {
				continue;
			}

			if ("SELECT".equals(upper)) {
				return false;
			}

			if ("DELETE".equals(upper) || "UPDATE".equals(upper) || "FETCH".equals(upper)) {
				return true;
			}

			if (";".equals(text) || "BEGIN".equals(upper) || "END".equals(upper) || "GO".equals(upper)) {
				break;
			}
		}
		return false;
	}

	private static String normalizeIdentifier(String text) {
		if (text == null) {
			return "";
		}
		String trimmed = text.trim();
		if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() >= 2) {
			trimmed = trimmed.substring(1, trimmed.length() - 1).replace("]]", "]");
		}
		return trimmed;
	}
}
