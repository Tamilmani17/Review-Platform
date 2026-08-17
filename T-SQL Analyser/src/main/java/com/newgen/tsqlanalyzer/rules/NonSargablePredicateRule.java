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

final class NonSargablePredicateRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor("TSA-PERF-001",
			"Function applied to a predicate column", Severity.MAJOR, IssueType.PERFORMANCE,
			"Functions on WHERE or JOIN columns can make predicates non-SARGable and prevent index seeks.");

	private static final Set<String> TARGET_FUNCTIONS = new HashSet<String>(Arrays.asList(
			"LTRIM", "RTRIM", "LOWER", "UPPER", "ISNULL", "COALESCE", "SUBSTRING", "YEAR", "MONTH", "DAY", "CAST"));

	private static final Set<String> PREDICATE_TERMINATORS = new HashSet<String>(Arrays.asList(
			";", "GO", "BEGIN", "END", "SELECT", "INSERT", "UPDATE", "DELETE", "SET", "GROUP", "ORDER",
			"UNION", "EXCEPT", "INTERSECT", "RETURN", "EXEC", "EXECUTE", "MERGE", "PRINT"));

	private static final Set<String> NON_COLUMN_WORDS = new HashSet<String>(Arrays.asList(
			"NULL", "GETDATE", "SYSUTCDATETIME", "SYSDATETIME", "CURRENT_TIMESTAMP", "CASE", "DISTINCT", "TOP",
			"TRUE", "FALSE", "NEWID", "SCOPE_IDENTITY", "@@IDENTITY", "@@ROWCOUNT"));

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();
		Set<Integer> reportedOffsets = new HashSet<Integer>();

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			boolean isPredicateStart = false;
			if ("WHERE".equals(upper) || "HAVING".equals(upper)) {
				isPredicateStart = true;
			} else if ("ON".equals(upper) && i > 0) {
				isPredicateStart = true;
			}

			if (!isPredicateStart) {
				continue;
			}

			int parenDepth = 0;
			int j = i + 1;

			while (j < tokens.size()) {
				SqlToken current = tokens.get(j);
				String currentText = current.getText();
				String currentUpper = current.upper();

				if ("(".equals(currentText)) {
					parenDepth++;
				} else if (")".equals(currentText)) {
					if (parenDepth == 0) {
						break;
					}
					parenDepth--;
				}

				if (parenDepth == 0) {
					if (PREDICATE_TERMINATORS.contains(currentUpper) || ";".equals(currentText)) {
						break;
					}
					if ("ON".equals(upper) && ("WHERE".equals(currentUpper) || "JOIN".equals(currentUpper)
							|| "INNER".equals(currentUpper) || "LEFT".equals(currentUpper)
							|| "RIGHT".equals(currentUpper) || "CROSS".equals(currentUpper)
							|| "FULL".equals(currentUpper))) {
						break;
					}
				}

				if ("SELECT".equals(currentUpper)) {
					j++;
					continue;
				}

				if (TARGET_FUNCTIONS.contains(currentUpper)) {
					if (j + 1 < tokens.size() && "(".equals(tokens.get(j + 1).getText())) {
						if (isColumnReference(tokens, j + 2)) {
							if (reportedOffsets.add(current.getOffset())) {
								issues.add(createIssue(context, current));
							}
						}
					}
				} else if ("CONVERT".equals(currentUpper)) {
					if (j + 1 < tokens.size() && "(".equals(tokens.get(j + 1).getText())) {
						int argIndex = findConvertTargetArgument(tokens, j + 2);
						if (argIndex >= 0 && isColumnReference(tokens, argIndex)) {
							if (reportedOffsets.add(current.getOffset())) {
								issues.add(createIssue(context, current));
							}
						}
					}
				}

				j++;
			}
		}

		return issues;
	}

	private static int findConvertTargetArgument(List<SqlToken> tokens, int startIndex) {
		int parenDepth = 0;
		for (int k = startIndex; k < tokens.size() && k < startIndex + 20; k++) {
			String text = tokens.get(k).getText();
			if ("(".equals(text)) {
				parenDepth++;
			} else if (")".equals(text)) {
				if (parenDepth == 0) {
					return -1;
				}
				parenDepth--;
			} else if (",".equals(text) && parenDepth == 0) {
				return k + 1;
			}
		}
		return -1;
	}

	private static boolean isColumnReference(List<SqlToken> tokens, int index) {
		if (index >= tokens.size()) {
			return false;
		}

		SqlToken first = tokens.get(index);
		if (first.getKind() == SqlToken.TokenKind.VARIABLE) {
			return false;
		}

		if (first.getKind() != SqlToken.TokenKind.WORD) {
			return false;
		}

		String text = first.getText();
		if (text.startsWith("@") || text.startsWith("'") || text.startsWith("N'") || text.startsWith("#")) {
			return false;
		}

		String upper = first.upper();
		if (NON_COLUMN_WORDS.contains(upper)) {
			return false;
		}

		return true;
	}

	private static SqlIssue createIssue(AnalysisContext context, SqlToken token) {
		return new SqlIssue(DESCRIPTOR.getId(), DESCRIPTOR.getDefaultSeverity(), DESCRIPTOR.getType(),
				DESCRIPTOR.getTitle(),
				"A function is evaluated on a column used by a WHERE or JOIN predicate. SQL Server may scan instead of seek.",
				"Normalize the input once and compare the column directly. If stored values require transformation, consider a persisted indexed computed column.",
				token.getLine(), token.getColumn(), context.snippetForLine(token.getLine()));
	}
}
