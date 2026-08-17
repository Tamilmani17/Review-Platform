package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.core.SqlToken;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

public final class TsqlDmlSyntaxRule implements SqlRule {

	private static final RuleDescriptor SELECT_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-010",
			"SELECT Statement Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates SELECT statement syntax, clause ordering, JOIN ON conditions, GROUP BY/HAVING expressions, and column lists."
	);

	private static final RuleDescriptor INSERT_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-011",
			"INSERT Statement Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates INSERT statement syntax, target table, column count vs VALUES count matching, and VALUES tuples."
	);

	private static final RuleDescriptor UPDATE_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-012",
			"UPDATE Statement Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates UPDATE statement syntax, SET clause presence, assignment expressions, and column assignments."
	);

	private static final RuleDescriptor DELETE_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-013",
			"DELETE Statement Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates DELETE statement syntax and target table specification."
	);

	private static final RuleDescriptor MERGE_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-014",
			"MERGE Statement Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates MERGE statement syntax, USING clause, ON predicate, WHEN clauses, and terminating semicolon."
	);

	private static final Set<String> CLAUSE_KEYWORDS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"FROM", "WHERE", "GROUP", "HAVING", "ORDER", "UNION", "EXCEPT", "INTERSECT", "OPTION", "FOR"
	)));

	private static final Set<String> JOIN_KEYWORDS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"JOIN", "INNER", "LEFT", "RIGHT", "FULL", "CROSS"
	)));

	@Override
	public RuleDescriptor descriptor() {
		return SELECT_DESCRIPTOR;
	}

	@Override
	public List<RuleDescriptor> descriptors() {
		return Arrays.asList(SELECT_DESCRIPTOR, INSERT_DESCRIPTOR, UPDATE_DESCRIPTOR, DELETE_DESCRIPTOR, MERGE_DESCRIPTOR);
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			if ("SELECT".equals(upper)) {
				if (i > 0 && "FOR".equals(tokens.get(i - 1).upper())) {
					continue;
				}
				inspectSelect(context, tokens, i, issues);
			} else if ("INSERT".equals(upper)) {
				if (i > 0 && ("THEN".equals(tokens.get(i - 1).upper()) || "AFTER".equals(tokens.get(i - 1).upper())
						|| "FOR".equals(tokens.get(i - 1).upper()) || "INSTEAD".equals(tokens.get(i - 1).upper())
						|| ",".equals(tokens.get(i - 1).getText()))) {
					continue;
				}
				inspectInsert(context, tokens, i, issues);
			} else if ("UPDATE".equals(upper)) {
				// Skip UPDATE STATISTICS
				if (i + 1 < tokens.size() && "STATISTICS".equals(tokens.get(i + 1).upper())) {
					continue;
				}
				if (i > 0 && ("THEN".equals(tokens.get(i - 1).upper()) || "AFTER".equals(tokens.get(i - 1).upper())
						|| "FOR".equals(tokens.get(i - 1).upper()) || "INSTEAD".equals(tokens.get(i - 1).upper())
						|| ",".equals(tokens.get(i - 1).getText()))) {
					continue;
				}
				inspectUpdate(context, tokens, i, issues);
			} else if ("DELETE".equals(upper)) {
				if (i > 0 && ("THEN".equals(tokens.get(i - 1).upper()) || "AFTER".equals(tokens.get(i - 1).upper())
						|| "FOR".equals(tokens.get(i - 1).upper()) || "INSTEAD".equals(tokens.get(i - 1).upper())
						|| ",".equals(tokens.get(i - 1).getText()))) {
					continue;
				}
				inspectDelete(context, tokens, i, issues);
			} else if ("MERGE".equals(upper)) {
				inspectMerge(context, tokens, i, issues);
			}
		}

		return issues;
	}

	private void inspectSelect(AnalysisContext context, List<SqlToken> tokens, int selectIndex, List<SqlIssue> issues) {
		SqlToken selectToken = tokens.get(selectIndex);
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, selectIndex + 1);

		// Check if immediately followed by FROM or comma
		if (selectIndex + 1 < tokens.size()) {
			SqlToken next = tokens.get(selectIndex + 1);
			String nextUpper = next.upper();
			if ("FROM".equals(nextUpper)) {
				issues.add(new SqlIssue(
						SELECT_DESCRIPTOR.getId(),
						SELECT_DESCRIPTOR.getDefaultSeverity(),
						SELECT_DESCRIPTOR.getType(),
						"Empty SELECT column list",
						"SELECT keyword was directly followed by FROM with no columns or expressions specified.",
						"Specify the column list or expressions to select (e.g. SELECT col1, col2 FROM ...).",
						selectToken.getLine(),
						selectToken.getColumn(),
						context.snippetForLine(selectToken.getLine())
				));
			} else if (",".equals(next.getText())) {
				issues.add(new SqlIssue(
						SELECT_DESCRIPTOR.getId(),
						SELECT_DESCRIPTOR.getDefaultSeverity(),
						SELECT_DESCRIPTOR.getType(),
						"Leading comma in SELECT list",
						"Unexpected comma immediately following the SELECT keyword.",
						"Remove the leading comma in the SELECT list.",
						next.getLine(),
						next.getColumn(),
						context.snippetForLine(next.getLine())
				));
			}
		}

		// Inspect clauses within this SELECT statement boundary
		int parenDepth = 0;
		int lastFrom = -1;
		int lastWhere = -1;
		int lastGroup = -1;
		int lastHaving = -1;
		int lastOrder = -1;

		for (int i = selectIndex + 1; i < endBoundary; i++) {
			SqlToken token = tokens.get(i);
			String text = token.getText();
			String upper = token.upper();

			if ("(".equals(text)) {
				parenDepth++;
				continue;
			}
			if (")".equals(text)) {
				if (parenDepth == 0) {
					// Closing parenthesis of subquery terminates this SELECT query block
					break;
				}
				parenDepth = Math.max(0, parenDepth - 1);
				continue;
			}

			if (parenDepth == 0) {
				if ("UNION".equals(upper) || "EXCEPT".equals(upper) || "INTERSECT".equals(upper) || ";".equals(text) || "GO".equals(upper)) {
					break; // Query block ends at set operator or terminator
				}
				if (i > selectIndex + 1 && TsqlSyntaxSupport.STATEMENT_STARTERS.contains(upper)) {
					break; // Next statement begins
				}

				// Check for trailing comma before FROM or other clauses
				if (",".equals(text) && i + 1 < endBoundary) {
					SqlToken afterComma = tokens.get(i + 1);
					if (CLAUSE_KEYWORDS.contains(afterComma.upper()) || ";".equals(afterComma.getText()) || ")".equals(afterComma.getText())) {
						issues.add(new SqlIssue(
								SELECT_DESCRIPTOR.getId(),
								SELECT_DESCRIPTOR.getDefaultSeverity(),
								SELECT_DESCRIPTOR.getType(),
								"Trailing comma in expression list",
								"Trailing comma before the '" + afterComma.getText() + "' clause.",
								"Remove the extra trailing comma.",
								token.getLine(),
								token.getColumn(),
								context.snippetForLine(token.getLine())
						));
					}
				}

				if ("FROM".equals(upper)) {
					lastFrom = i;
					if (lastWhere != -1) {
						issues.add(new SqlIssue(
								SELECT_DESCRIPTOR.getId(),
								SELECT_DESCRIPTOR.getDefaultSeverity(),
								SELECT_DESCRIPTOR.getType(),
								"Misplaced FROM clause",
								"FROM clause cannot appear after a WHERE clause.",
								"Ensure FROM appears before WHERE in the SELECT statement.",
								token.getLine(),
								token.getColumn(),
								context.snippetForLine(token.getLine())
						));
					}
				} else if ("WHERE".equals(upper)) {
					lastWhere = i;
					if (lastGroup != -1) {
						issues.add(new SqlIssue(
								SELECT_DESCRIPTOR.getId(),
								SELECT_DESCRIPTOR.getDefaultSeverity(),
								SELECT_DESCRIPTOR.getType(),
								"Misplaced WHERE clause",
								"WHERE clause cannot appear after GROUP BY.",
								"Move the WHERE clause before GROUP BY.",
								token.getLine(),
								token.getColumn(),
								context.snippetForLine(token.getLine())
						));
					}
				} else if ("GROUP".equals(upper) && i + 1 < endBoundary && "BY".equals(tokens.get(i + 1).upper())) {
					lastGroup = i;
				} else if ("HAVING".equals(upper)) {
					lastHaving = i;
					if (lastFrom == -1) {
						issues.add(new SqlIssue(
								SELECT_DESCRIPTOR.getId(),
								SELECT_DESCRIPTOR.getDefaultSeverity(),
								SELECT_DESCRIPTOR.getType(),
								"Misplaced HAVING clause",
								"HAVING clause appeared without a preceding FROM / GROUP BY clause.",
								"Ensure HAVING follows GROUP BY.",
								token.getLine(),
								token.getColumn(),
								context.snippetForLine(token.getLine())
						));
					}
				} else if ("ORDER".equals(upper) && i + 1 < endBoundary && "BY".equals(tokens.get(i + 1).upper())) {
					lastOrder = i;
				} else if ("JOIN".equals(upper) || ("INNER".equals(upper) || "LEFT".equals(upper) || "RIGHT".equals(upper) || "FULL".equals(upper) || "CROSS".equals(upper))
						&& (i + 1 < endBoundary && "JOIN".equals(tokens.get(i + 1).upper()) || (i + 2 < endBoundary && "OUTER".equals(tokens.get(i + 1).upper()) && "JOIN".equals(tokens.get(i + 2).upper())))) {
					inspectJoinCondition(context, tokens, i, endBoundary, issues);
				}
			}
		}
	}

	private void inspectJoinCondition(AnalysisContext context, List<SqlToken> tokens, int joinIndex, int endBoundary, List<SqlIssue> issues) {
		SqlToken joinToken = tokens.get(joinIndex);
		boolean isCross = "CROSS".equals(joinToken.upper());

		// Advance past JOIN keywords to find table and ON
		int curr = joinIndex + 1;
		while (curr < endBoundary && ("OUTER".equals(tokens.get(curr).upper()) || "JOIN".equals(tokens.get(curr).upper()))) {
			curr++;
		}

		if (curr >= endBoundary || CLAUSE_KEYWORDS.contains(tokens.get(curr).upper())) {
			issues.add(new SqlIssue(
					SELECT_DESCRIPTOR.getId(),
					SELECT_DESCRIPTOR.getDefaultSeverity(),
					SELECT_DESCRIPTOR.getType(),
					"Missing table in JOIN",
					"JOIN clause is missing the target joined table reference.",
					"Specify the table or subquery to join (e.g. JOIN dbo.Customer c ON ...).",
					joinToken.getLine(),
					joinToken.getColumn(),
					context.snippetForLine(joinToken.getLine())
			));
			return;
		}

		// Find ON clause before the next join or clause keyword
		if (!isCross) {
			int parenDepth = 0;
			boolean hasOn = false;
			for (int k = curr; k < endBoundary; k++) {
				SqlToken tok = tokens.get(k);
				String upper = tok.upper();
				String text = tok.getText();

				if ("(".equals(text)) {
					parenDepth++;
					continue;
				}
				if (")".equals(text)) {
					parenDepth = Math.max(0, parenDepth - 1);
					continue;
				}
				if (parenDepth == 0) {
					if ("ON".equals(upper)) {
						hasOn = true;
						// Check if ON has a predicate condition
						if (k + 1 >= endBoundary || CLAUSE_KEYWORDS.contains(tokens.get(k + 1).upper()) || JOIN_KEYWORDS.contains(tokens.get(k + 1).upper())) {
							issues.add(new SqlIssue(
									SELECT_DESCRIPTOR.getId(),
									SELECT_DESCRIPTOR.getDefaultSeverity(),
									SELECT_DESCRIPTOR.getType(),
									"Empty ON join condition",
									"JOIN ON clause is missing the join predicate condition.",
									"Specify a join condition after ON (e.g. ON a.id = b.id).",
									tok.getLine(),
									tok.getColumn(),
									context.snippetForLine(tok.getLine())
							));
						}
						break;
					}
					if (CLAUSE_KEYWORDS.contains(upper) || JOIN_KEYWORDS.contains(upper) || ";".equals(text)) {
						break;
					}
				}
			}

			if (!hasOn) {
				issues.add(new SqlIssue(
						SELECT_DESCRIPTOR.getId(),
						SELECT_DESCRIPTOR.getDefaultSeverity(),
						SELECT_DESCRIPTOR.getType(),
						"Missing ON condition in JOIN",
						"Non-cross JOIN requires an 'ON' predicate condition.",
						"Add an 'ON <condition>' clause to the JOIN, or use CROSS JOIN if Cartesian product is intentional.",
						joinToken.getLine(),
						joinToken.getColumn(),
						context.snippetForLine(joinToken.getLine())
				));
			}
		}
	}

	private void inspectInsert(AnalysisContext context, List<SqlToken> tokens, int insertIndex, List<SqlIssue> issues) {
		SqlToken insertToken = tokens.get(insertIndex);
		int endBoundary = findInsertStatementEnd(tokens, insertIndex + 1);

		int targetIndex = insertIndex + 1;
		if (targetIndex < endBoundary && "INTO".equals(tokens.get(targetIndex).upper())) {
			targetIndex++;
		}

		if (targetIndex >= endBoundary || "VALUES".equals(tokens.get(targetIndex).upper()) || "SELECT".equals(tokens.get(targetIndex).upper()) || "(".equals(tokens.get(targetIndex).getText())) {
			issues.add(new SqlIssue(
					INSERT_DESCRIPTOR.getId(),
					INSERT_DESCRIPTOR.getDefaultSeverity(),
					INSERT_DESCRIPTOR.getType(),
					"Missing target table in INSERT",
					"INSERT statement is missing the destination table name.",
					"Specify the target table after INSERT INTO (e.g. INSERT INTO dbo.MyTable ...).",
					insertToken.getLine(),
					insertToken.getColumn(),
					context.snippetForLine(insertToken.getLine())
			));
			return;
		}

		// Count explicit columns if specified: INSERT INTO tbl (col1, col2)
		int explicitColumns = 0;
		int valuesStartIndex = -1;
		int afterTarget = targetIndex + 1;

		// Skip schema qualifiers like dbo.Table
		while (afterTarget < endBoundary && (".".equals(tokens.get(afterTarget).getText()) || (afterTarget > 0 && ".".equals(tokens.get(afterTarget - 1).getText())))) {
			afterTarget++;
		}

		if (afterTarget < endBoundary && "(".equals(tokens.get(afterTarget).getText())) {
			// Count columns in column list
			int depth = 1;
			int colIdx = afterTarget + 1;
			int cols = 0;
			boolean lastWasComma = true;
			while (colIdx < endBoundary && depth > 0) {
				String text = tokens.get(colIdx).getText();
				if ("(".equals(text)) {
					depth++;
				} else if (")".equals(text)) {
					depth--;
					if (depth == 0) {
						if (lastWasComma) {
							issues.add(new SqlIssue(
									INSERT_DESCRIPTOR.getId(),
									INSERT_DESCRIPTOR.getDefaultSeverity(),
									INSERT_DESCRIPTOR.getType(),
									"Trailing comma in INSERT column list",
									"Trailing comma before the closing parenthesis of the INSERT column list.",
									"Remove the trailing comma in the INSERT column specification.",
									tokens.get(colIdx).getLine(),
									tokens.get(colIdx).getColumn(),
									context.snippetForLine(tokens.get(colIdx).getLine())
							));
						}
						afterTarget = colIdx + 1;
						break;
					}
				} else if (",".equals(text) && depth == 1) {
					lastWasComma = true;
				} else if (depth == 1) {
					if (lastWasComma) {
						cols++;
						lastWasComma = false;
					}
				}
				colIdx++;
			}
			explicitColumns = cols;
		}

		// Look for VALUES / SELECT / EXEC / DEFAULT VALUES / OUTPUT / WITH / (
		boolean hasBody = false;
		for (int j = afterTarget; j < endBoundary; j++) {
			String upper = tokens.get(j).upper();
			String text = tokens.get(j).getText();
			if ("VALUES".equals(upper)) {
				hasBody = true;
				valuesStartIndex = j;
				break;
			}
			if ("SELECT".equals(upper) || "EXEC".equals(upper) || "EXECUTE".equals(upper)
					|| "DEFAULT".equals(upper) || "OUTPUT".equals(upper) || "WITH".equals(upper)
					|| "(".equals(text)) {
				hasBody = true;
				break;
			}
		}

		if (!hasBody) {
			issues.add(new SqlIssue(
					INSERT_DESCRIPTOR.getId(),
					INSERT_DESCRIPTOR.getDefaultSeverity(),
					INSERT_DESCRIPTOR.getType(),
					"Missing source in INSERT statement",
					"INSERT statement must contain VALUES, SELECT, EXEC, or DEFAULT VALUES.",
					"Add a VALUES (...), SELECT ..., or DEFAULT VALUES clause to the INSERT statement.",
					insertToken.getLine(),
					insertToken.getColumn(),
					context.snippetForLine(insertToken.getLine())
			));
		} else if (valuesStartIndex != -1 && explicitColumns > 0) {
			// Validate first VALUES tuple item count against explicitColumns count
			int valParen = valuesStartIndex + 1;
			if (valParen < endBoundary && "(".equals(tokens.get(valParen).getText())) {
				int valItems = countTupleItems(tokens, valParen, endBoundary);
				if (valItems > 0 && valItems != explicitColumns) {
					issues.add(new SqlIssue(
							INSERT_DESCRIPTOR.getId(),
							INSERT_DESCRIPTOR.getDefaultSeverity(),
							INSERT_DESCRIPTOR.getType(),
							"Column count and VALUES count mismatch",
							"INSERT specifies " + explicitColumns + " column(s) but VALUES clause has " + valItems + " value(s).",
							"Ensure the number of values in the VALUES clause matches the number of specified target columns.",
							tokens.get(valParen).getLine(),
							tokens.get(valParen).getColumn(),
							context.snippetForLine(tokens.get(valParen).getLine())
					));
				}
			}
		}
	}

	private int findInsertStatementEnd(List<SqlToken> tokens, int startIdx) {
		int parenDepth = 0;
		boolean seenSource = false;

		for (int i = startIdx; i < tokens.size(); i++) {
			SqlToken tok = tokens.get(i);
			String text = tok.getText();
			String upper = tok.upper();

			if ("(".equals(text)) {
				parenDepth++;
				continue;
			}
			if (")".equals(text)) {
				if (parenDepth == 0) {
					return i;
				}
				parenDepth = Math.max(0, parenDepth - 1);
				continue;
			}

			if (parenDepth == 0) {
				if (";".equals(text) || "GO".equals(upper)) {
					return i;
				}

				if ("VALUES".equals(upper) || "SELECT".equals(upper) || "EXEC".equals(upper)
						|| "EXECUTE".equals(upper) || "DEFAULT".equals(upper) || "WITH".equals(upper)) {
					seenSource = true;
				} else if (seenSource) {
					if (TsqlSyntaxSupport.STATEMENT_STARTERS.contains(upper)) {
						return i;
					}
				} else {
					if (TsqlSyntaxSupport.STATEMENT_STARTERS.contains(upper)
							&& !"SELECT".equals(upper) && !"EXEC".equals(upper) && !"EXECUTE".equals(upper) && !"WITH".equals(upper)) {
						return i;
					}
				}
			}
		}
		return tokens.size();
	}

	private int countTupleItems(List<SqlToken> tokens, int openParenIdx, int endBoundary) {
		int depth = 1;
		int count = 0;
		boolean lastWasComma = true;
		for (int i = openParenIdx + 1; i < endBoundary && depth > 0; i++) {
			String text = tokens.get(i).getText();
			if ("(".equals(text)) {
				depth++;
			} else if (")".equals(text)) {
				depth--;
				if (depth == 0) {
					break;
				}
			} else if (",".equals(text) && depth == 1) {
				lastWasComma = true;
			} else if (depth == 1) {
				if (lastWasComma) {
					count++;
					lastWasComma = false;
				}
			}
		}
		return count;
	}

	private void inspectUpdate(AnalysisContext context, List<SqlToken> tokens, int updateIndex, List<SqlIssue> issues) {
		SqlToken updateToken = tokens.get(updateIndex);
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, updateIndex + 1);

		int setIndex = -1;
		int parenDepth = 0;
		for (int i = updateIndex + 1; i < endBoundary; i++) {
			SqlToken tok = tokens.get(i);
			if ("(".equals(tok.getText())) {
				parenDepth++;
			} else if (")".equals(tok.getText())) {
				parenDepth = Math.max(0, parenDepth - 1);
			} else if (parenDepth == 0 && "SET".equals(tok.upper())) {
				setIndex = i;
				break;
			}
		}

		if (setIndex == -1) {
			issues.add(new SqlIssue(
					UPDATE_DESCRIPTOR.getId(),
					UPDATE_DESCRIPTOR.getDefaultSeverity(),
					UPDATE_DESCRIPTOR.getType(),
					"Missing SET clause in UPDATE",
					"UPDATE statement must contain a SET clause defining column assignments.",
					"Add a 'SET <col> = <value>' clause to the UPDATE statement.",
					updateToken.getLine(),
					updateToken.getColumn(),
					context.snippetForLine(updateToken.getLine())
			));
			return;
		}

		// Inspect SET assignments
		if (setIndex + 1 >= endBoundary || "WHERE".equals(tokens.get(setIndex + 1).upper()) || "FROM".equals(tokens.get(setIndex + 1).upper()) || ";".equals(tokens.get(setIndex + 1).getText())) {
			issues.add(new SqlIssue(
					UPDATE_DESCRIPTOR.getId(),
					UPDATE_DESCRIPTOR.getDefaultSeverity(),
					UPDATE_DESCRIPTOR.getType(),
					"Empty SET clause in UPDATE",
					"UPDATE SET clause is missing column assignments.",
					"Specify at least one column assignment in the SET clause (e.g. SET Status = 'Active').",
					tokens.get(setIndex).getLine(),
					tokens.get(setIndex).getColumn(),
					context.snippetForLine(tokens.get(setIndex).getLine())
			));
		}
	}

	private void inspectDelete(AnalysisContext context, List<SqlToken> tokens, int deleteIndex, List<SqlIssue> issues) {
		SqlToken deleteToken = tokens.get(deleteIndex);
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, deleteIndex + 1);

		int targetIndex = deleteIndex + 1;
		if (targetIndex < endBoundary && "FROM".equals(tokens.get(targetIndex).upper())) {
			targetIndex++;
		}

		if (targetIndex >= endBoundary || "WHERE".equals(tokens.get(targetIndex).upper()) || ";".equals(tokens.get(targetIndex).getText())) {
			issues.add(new SqlIssue(
					DELETE_DESCRIPTOR.getId(),
					DELETE_DESCRIPTOR.getDefaultSeverity(),
					DELETE_DESCRIPTOR.getType(),
					"Missing target table in DELETE",
					"DELETE statement is missing the target table name.",
					"Specify the target table after DELETE or DELETE FROM (e.g. DELETE FROM dbo.AuditLog WHERE ...).",
					deleteToken.getLine(),
					deleteToken.getColumn(),
					context.snippetForLine(deleteToken.getLine())
			));
		}
	}

	private void inspectMerge(AnalysisContext context, List<SqlToken> tokens, int mergeIndex, List<SqlIssue> issues) {
		SqlToken mergeToken = tokens.get(mergeIndex);
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, mergeIndex + 1);

		boolean hasUsing = false;
		boolean hasOn = false;
		boolean hasWhen = false;

		int parenDepth = 0;
		for (int i = mergeIndex + 1; i < endBoundary; i++) {
			SqlToken tok = tokens.get(i);
			String upper = tok.upper();
			if ("(".equals(tok.getText())) {
				parenDepth++;
			} else if (")".equals(tok.getText())) {
				parenDepth = Math.max(0, parenDepth - 1);
			} else if (parenDepth == 0) {
				if ("USING".equals(upper)) hasUsing = true;
				if ("ON".equals(upper)) hasOn = true;
				if ("WHEN".equals(upper)) hasWhen = true;
			}
		}

		if (!hasUsing) {
			issues.add(new SqlIssue(
					MERGE_DESCRIPTOR.getId(),
					MERGE_DESCRIPTOR.getDefaultSeverity(),
					MERGE_DESCRIPTOR.getType(),
					"Missing USING clause in MERGE",
					"MERGE statement must contain a USING clause specifying the source table or query.",
					"Add 'USING <source> ON <condition>' to the MERGE statement.",
					mergeToken.getLine(),
					mergeToken.getColumn(),
					context.snippetForLine(mergeToken.getLine())
			));
		}

		if (!hasOn) {
			issues.add(new SqlIssue(
					MERGE_DESCRIPTOR.getId(),
					MERGE_DESCRIPTOR.getDefaultSeverity(),
					MERGE_DESCRIPTOR.getType(),
					"Missing ON clause in MERGE",
					"MERGE statement must contain an ON match condition predicate.",
					"Specify an ON join predicate in the MERGE statement (e.g. ON target.id = source.id).",
					mergeToken.getLine(),
					mergeToken.getColumn(),
					context.snippetForLine(mergeToken.getLine())
			));
		}

		if (!hasWhen) {
			issues.add(new SqlIssue(
					MERGE_DESCRIPTOR.getId(),
					MERGE_DESCRIPTOR.getDefaultSeverity(),
					MERGE_DESCRIPTOR.getType(),
					"Missing WHEN clause in MERGE",
					"MERGE statement must specify at least one WHEN MATCHED or WHEN NOT MATCHED clause.",
					"Add at least one 'WHEN MATCHED THEN ...' or 'WHEN NOT MATCHED THEN INSERT ...' clause.",
					mergeToken.getLine(),
					mergeToken.getColumn(),
					context.snippetForLine(mergeToken.getLine())
			));
		}

		// Strictly check for terminating semicolon for MERGE (MSSQL requires MERGE to end in ;)
		if (endBoundary >= tokens.size() || !";".equals(tokens.get(endBoundary).getText())) {
			issues.add(new SqlIssue(
					MERGE_DESCRIPTOR.getId(),
					MERGE_DESCRIPTOR.getDefaultSeverity(),
					MERGE_DESCRIPTOR.getType(),
					"MERGE statement must terminate with a semicolon",
					"A MERGE statement in Microsoft SQL Server must always be terminated with a semicolon (;).",
					"Add a terminating semicolon (;) to the end of the MERGE statement.",
					mergeToken.getLine(),
					mergeToken.getColumn(),
					context.snippetForLine(mergeToken.getLine())
			));
		}
	}
}
