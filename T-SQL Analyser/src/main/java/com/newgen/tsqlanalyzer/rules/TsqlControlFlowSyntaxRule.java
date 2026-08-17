package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.core.SqlToken;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

public final class TsqlControlFlowSyntaxRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-003",
			"Control-of-Flow & Block Structure Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates BEGIN...END block balance, TRY...CATCH structure, IF/ELSE statements, WHILE loops, and CASE expressions."
	);

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();

		inspectBeginEndAndTryCatch(context, tokens, issues);
		inspectCaseExpressions(context, tokens, issues);
		inspectIfElseAndWhile(context, tokens, issues);

		return issues;
	}

	private static class BlockItem {
		final String type; // "BEGIN", "BEGIN_TRY", "BEGIN_CATCH", "CASE"
		final SqlToken token;

		BlockItem(String type, SqlToken token) {
			this.type = type;
			this.token = token;
		}
	}

	private void inspectBeginEndAndTryCatch(AnalysisContext context, List<SqlToken> tokens, List<SqlIssue> issues) {
		Stack<BlockItem> blockStack = new Stack<BlockItem>();
		SqlToken lastEndTryToken = null;

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			if ("BEGIN".equals(upper)) {
				// Check if followed by TRAN/TRANSACTION/DISTRIBUTED
				if (i + 1 < tokens.size()) {
					String nextUpper = tokens.get(i + 1).upper();
					if ("TRAN".equals(nextUpper) || "TRANSACTION".equals(nextUpper) || "DISTRIBUTED".equals(nextUpper)) {
						continue; // Handled as transaction, not BEGIN...END block
					}
					if ("TRY".equals(nextUpper)) {
						blockStack.push(new BlockItem("BEGIN_TRY", token));
						i++;
						continue;
					}
					if ("CATCH".equals(nextUpper)) {
						if (lastEndTryToken == null) {
							issues.add(new SqlIssue(
									DESCRIPTOR.getId(),
									DESCRIPTOR.getDefaultSeverity(),
									DESCRIPTOR.getType(),
									"BEGIN CATCH without preceding END TRY",
									"BEGIN CATCH block must immediately follow an END TRY block.",
									"Ensure BEGIN CATCH immediately follows END TRY in error handling blocks.",
									token.getLine(),
									token.getColumn(),
									context.snippetForLine(token.getLine())
							));
						}
						lastEndTryToken = null;
						blockStack.push(new BlockItem("BEGIN_CATCH", token));
						i++;
						continue;
					}
				}
				blockStack.push(new BlockItem("BEGIN", token));
				continue;
			}

			if ("END".equals(upper)) {
				if (i + 1 < tokens.size()) {
					String nextUpper = tokens.get(i + 1).upper();
					if ("TRY".equals(nextUpper)) {
						if (blockStack.isEmpty() || !"BEGIN_TRY".equals(blockStack.peek().type)) {
							issues.add(new SqlIssue(
									DESCRIPTOR.getId(),
									DESCRIPTOR.getDefaultSeverity(),
									DESCRIPTOR.getType(),
									"Mismatched END TRY",
									"END TRY found without an open BEGIN TRY block.",
									"Ensure every END TRY matches an open BEGIN TRY block.",
									token.getLine(),
									token.getColumn(),
									context.snippetForLine(token.getLine())
							));
						} else {
							blockStack.pop();
							lastEndTryToken = token;
						}
						i++;
						continue;
					}
					if ("CATCH".equals(nextUpper)) {
						if (blockStack.isEmpty() || !"BEGIN_CATCH".equals(blockStack.peek().type)) {
							issues.add(new SqlIssue(
									DESCRIPTOR.getId(),
									DESCRIPTOR.getDefaultSeverity(),
									DESCRIPTOR.getType(),
									"Mismatched END CATCH",
									"END CATCH found without an open BEGIN CATCH block.",
									"Ensure every END CATCH matches an open BEGIN CATCH block.",
									token.getLine(),
									token.getColumn(),
									context.snippetForLine(token.getLine())
							));
						} else {
							blockStack.pop();
						}
						i++;
						continue;
					}
				}

				// Regular END for BEGIN or CASE
				if (blockStack.isEmpty()) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Orphan END statement",
							"An 'END' keyword was found without a matching open 'BEGIN' or 'CASE' block.",
							"Remove the unnecessary END keyword or verify block opening statements.",
							token.getLine(),
							token.getColumn(),
							context.snippetForLine(token.getLine())
					));
				} else {
					BlockItem top = blockStack.peek();
					if ("CASE".equals(top.type) || "BEGIN".equals(top.type)) {
						blockStack.pop();
					} else {
						// Attempting to close a TRY or CATCH with plain END
						issues.add(new SqlIssue(
								DESCRIPTOR.getId(),
								DESCRIPTOR.getDefaultSeverity(),
								DESCRIPTOR.getType(),
								"Invalid END keyword for " + top.type,
								"Expected 'END TRY' or 'END CATCH' to close the open " + top.type + " block.",
								"Use 'END TRY' or 'END CATCH' respectively to close TRY/CATCH blocks.",
								token.getLine(),
								token.getColumn(),
								context.snippetForLine(token.getLine())
						));
						blockStack.pop();
					}
				}
				continue;
			}

			if ("CASE".equals(upper)) {
				blockStack.push(new BlockItem("CASE", token));
			}
		}

		// Any unclosed blocks remaining
		while (!blockStack.isEmpty()) {
			BlockItem unclosed = blockStack.pop();
			String blockName = unclosed.type.replace('_', ' ');
			issues.add(new SqlIssue(
					DESCRIPTOR.getId(),
					DESCRIPTOR.getDefaultSeverity(),
					DESCRIPTOR.getType(),
					"Unclosed " + blockName + " block",
					"An open " + blockName + " block was not closed with a matching END statement before the end of the batch.",
					"Add a corresponding 'END" + ("BEGIN".equals(unclosed.type) || "CASE".equals(unclosed.type) ? "" : " " + unclosed.type.substring(6)) + "' to close the block.",
					unclosed.token.getLine(),
					unclosed.token.getColumn(),
					context.snippetForLine(unclosed.token.getLine())
			));
		}
	}

	private void inspectCaseExpressions(AnalysisContext context, List<SqlToken> tokens, List<SqlIssue> issues) {
		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			if (!"CASE".equals(token.upper())) {
				continue;
			}

			int caseDepth = 1;
			int parenDepth = 0;
			boolean hasWhen = false;
			boolean insideWhen = false;
			boolean hasThenForCurrentWhen = false;

			for (int j = i + 1; j < tokens.size(); j++) {
				SqlToken next = tokens.get(j);
				String upper = next.upper();
				String text = next.getText();

				if ("(".equals(text)) {
					parenDepth++;
					continue;
				}
				if (")".equals(text)) {
					parenDepth = Math.max(0, parenDepth - 1);
					continue;
				}

				if (parenDepth == 0) {
					if ("CASE".equals(upper)) {
						caseDepth++;
					} else if ("END".equals(upper)) {
						caseDepth--;
						if (caseDepth == 0) {
							if (insideWhen && !hasThenForCurrentWhen) {
								issues.add(new SqlIssue(
										DESCRIPTOR.getId(),
										DESCRIPTOR.getDefaultSeverity(),
										DESCRIPTOR.getType(),
										"Missing THEN in CASE expression",
										"A WHEN branch in a CASE expression was closed without a THEN clause.",
										"Add 'THEN <expression>' for every WHEN branch in a CASE statement.",
										next.getLine(),
										next.getColumn(),
										context.snippetForLine(next.getLine())
								));
							}
							break;
						}
					} else if (caseDepth == 1) {
						if ("WHEN".equals(upper)) {
							if (insideWhen && !hasThenForCurrentWhen) {
								issues.add(new SqlIssue(
										DESCRIPTOR.getId(),
										DESCRIPTOR.getDefaultSeverity(),
										DESCRIPTOR.getType(),
										"Missing THEN in CASE expression",
										"A WHEN branch in a CASE expression was followed by another WHEN without a THEN clause.",
										"Add 'THEN <expression>' for each WHEN condition.",
										next.getLine(),
										next.getColumn(),
										context.snippetForLine(next.getLine())
								));
							}
							hasWhen = true;
							insideWhen = true;
							hasThenForCurrentWhen = false;
						} else if ("THEN".equals(upper)) {
							if (!insideWhen) {
								issues.add(new SqlIssue(
										DESCRIPTOR.getId(),
										DESCRIPTOR.getDefaultSeverity(),
										DESCRIPTOR.getType(),
										"Misplaced THEN in CASE expression",
										"A THEN clause appeared without a preceding WHEN condition.",
										"Ensure every THEN clause follows a WHEN condition in CASE expressions.",
										next.getLine(),
										next.getColumn(),
										context.snippetForLine(next.getLine())
								));
							}
							hasThenForCurrentWhen = true;
						}
					}
				}
			}

			if (!hasWhen) {
				issues.add(new SqlIssue(
						DESCRIPTOR.getId(),
						DESCRIPTOR.getDefaultSeverity(),
						DESCRIPTOR.getType(),
						"CASE expression without WHEN",
						"A CASE expression must contain at least one WHEN ... THEN branch.",
						"Add at least one 'WHEN <condition> THEN <result>' to the CASE expression.",
						token.getLine(),
						token.getColumn(),
						context.snippetForLine(token.getLine())
				));
			}
		}
	}

	private void inspectIfElseAndWhile(AnalysisContext context, List<SqlToken> tokens, List<SqlIssue> issues) {
		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			if ("IF".equals(upper)) {
				if (i + 1 >= tokens.size() || isStatementBoundaryOrStarter(tokens.get(i + 1))) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Missing condition in IF statement",
							"An IF statement was declared without a conditional expression.",
							"Specify a valid boolean condition after the IF keyword (e.g. IF @count > 0).",
							token.getLine(),
							token.getColumn(),
							context.snippetForLine(token.getLine())
					));
				}
			} else if ("WHILE".equals(upper)) {
				if (i + 1 >= tokens.size() || isStatementBoundaryOrStarter(tokens.get(i + 1))) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Missing condition in WHILE loop",
							"A WHILE loop was declared without a loop condition.",
							"Specify a loop conditional expression after the WHILE keyword (e.g. WHILE @i < 10).",
							token.getLine(),
							token.getColumn(),
							context.snippetForLine(token.getLine())
					));
				}
			}
		}
	}

	private static boolean isStatementBoundaryOrStarter(SqlToken next) {
		String upper = next.upper();
		String text = next.getText();
		return ";".equals(text) || "BEGIN".equals(upper) || "END".equals(upper) || "GO".equals(upper);
	}
}
