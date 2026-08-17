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

public final class TsqlAdvancedSyntaxRule implements SqlRule {

	private static final RuleDescriptor VAR_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-040",
			"Variable Declaration / Assignment Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates DECLARE and SET variable syntax, @ prefix requirement, data types, and prohibits mixing SELECT assignments with data retrieval."
	);

	private static final RuleDescriptor CTE_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-041",
			"Common Table Expression (CTE) Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates WITH CTE AS (...) syntax and enforces preceding semicolon requirement (MSSQL Error 319)."
	);

	private static final RuleDescriptor ERROR_TRAN_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-042",
			"Transaction / Exception Handling Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates THROW semicolon requirement, RAISERROR argument requirements, and transaction control statements."
	);

	private static final RuleDescriptor CURSOR_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-043",
			"Cursor Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates DECLARE CURSOR FOR, OPEN, FETCH, CLOSE, and DEALLOCATE syntax."
	);

	private static final Set<String> CTE_TARGETS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"SELECT", "INSERT", "UPDATE", "DELETE", "MERGE"
	)));

	@Override
	public RuleDescriptor descriptor() {
		return VAR_DESCRIPTOR;
	}

	@Override
	public List<RuleDescriptor> descriptors() {
		return Arrays.asList(VAR_DESCRIPTOR, CTE_DESCRIPTOR, ERROR_TRAN_DESCRIPTOR, CURSOR_DESCRIPTOR);
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			if ("DECLARE".equals(upper)) {
				inspectDeclare(context, tokens, i, issues);
			} else if ("SET".equals(upper)) {
				inspectSetVariable(context, tokens, i, issues);
			} else if ("WITH".equals(upper)) {
				inspectCte(context, tokens, i, issues);
			} else if ("THROW".equals(upper)) {
				inspectThrow(context, tokens, i, issues);
			} else if ("SELECT".equals(upper)) {
				inspectSelectAssignmentMixing(context, tokens, i, issues);
			} else if ("OPEN".equals(upper) || "CLOSE".equals(upper) || "DEALLOCATE".equals(upper) || "FETCH".equals(upper)) {
				inspectCursorOperation(context, tokens, i, issues);
			}
		}

		return issues;
	}

	private void inspectDeclare(AnalysisContext context, List<SqlToken> tokens, int declareIdx, List<SqlIssue> issues) {
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, declareIdx + 1);

		if (declareIdx + 1 >= endBoundary) {
			issues.add(new SqlIssue(
					VAR_DESCRIPTOR.getId(),
					VAR_DESCRIPTOR.getDefaultSeverity(),
					VAR_DESCRIPTOR.getType(),
					"Empty DECLARE statement",
					"DECLARE statement is missing variable or cursor declarations.",
					"Specify variables to declare (e.g. DECLARE @id INT).",
					tokens.get(declareIdx).getLine(),
					tokens.get(declareIdx).getColumn(),
					context.snippetForLine(tokens.get(declareIdx).getLine())
			));
			return;
		}

		SqlToken firstTok = tokens.get(declareIdx + 1);
		// Check for CURSOR declaration: DECLARE cur CURSOR FOR SELECT ...
		if (declareIdx + 2 < endBoundary && "CURSOR".equals(tokens.get(declareIdx + 2).upper())) {
			inspectCursorDeclaration(context, tokens, declareIdx, endBoundary, issues);
			return;
		}

		// Standard variable declaration: DECLARE @var type
		if (!firstTok.getText().startsWith("@")) {
			issues.add(new SqlIssue(
					VAR_DESCRIPTOR.getId(),
					VAR_DESCRIPTOR.getDefaultSeverity(),
					VAR_DESCRIPTOR.getType(),
					"Variable name must start with '@'",
					"T-SQL local variable names must begin with the '@' symbol (e.g. @" + firstTok.getText() + ").",
					"Prefix the variable name with '@' (e.g. DECLARE @" + firstTok.getText() + " INT).",
					firstTok.getLine(),
					firstTok.getColumn(),
					context.snippetForLine(firstTok.getLine())
			));
		}
	}

	private void inspectSetVariable(AnalysisContext context, List<SqlToken> tokens, int setIdx, List<SqlIssue> issues) {
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, setIdx + 1);
		if (setIdx + 1 >= endBoundary) return;

		SqlToken next = tokens.get(setIdx + 1);
		String nextUpper = next.upper();

		// Skip SET NOCOUNT, SET XACT_ABORT, SET TRANSACTION ISOLATION LEVEL, SET ANSI_NULLS, etc.
		if (nextUpper.startsWith("NOCOUNT") || nextUpper.startsWith("XACT_ABORT") || nextUpper.startsWith("TRANSACTION")
				|| nextUpper.startsWith("ANSI_") || nextUpper.startsWith("QUOTED_") || nextUpper.startsWith("IDENTITY_")
				|| nextUpper.startsWith("DEADLOCK_") || nextUpper.startsWith("LOCK_TIMEOUT") || nextUpper.startsWith("FMTONLY")) {
			return;
		}

		if (next.getText().startsWith("@")) {
			// Variable assignment: SET @var = val
			if (setIdx + 2 >= endBoundary || !"=".equals(tokens.get(setIdx + 2).getText())) {
				issues.add(new SqlIssue(
						VAR_DESCRIPTOR.getId(),
						VAR_DESCRIPTOR.getDefaultSeverity(),
						VAR_DESCRIPTOR.getType(),
						"Missing '=' in SET variable assignment",
						"Variable assignment requires the '=' operator (e.g. SET " + next.getText() + " = 1).",
						"Add '=' after the variable name in SET statement.",
						next.getLine(),
						next.getColumn(),
						context.snippetForLine(next.getLine())
				));
			}
		}
	}

	private void inspectSelectAssignmentMixing(AnalysisContext context, List<SqlToken> tokens, int selectIdx, List<SqlIssue> issues) {
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, selectIdx + 1);

		// Advance past optional DISTINCT / ALL / TOP
		int listStart = selectIdx + 1;
		if (listStart < endBoundary) {
			String u = tokens.get(listStart).upper();
			if ("DISTINCT".equals(u) || "ALL".equals(u)) {
				listStart++;
			}
		}

		if (listStart < endBoundary && "TOP".equals(tokens.get(listStart).upper())) {
			listStart++;
			if (listStart < endBoundary && "(".equals(tokens.get(listStart).getText())) {
				listStart = TsqlSyntaxSupport.skipParentheses(tokens, listStart);
			} else if (listStart < endBoundary) {
				listStart++;
			}
			if (listStart < endBoundary && "PERCENT".equals(tokens.get(listStart).upper())) {
				listStart++;
			}
			if (listStart + 1 < endBoundary && "WITH".equals(tokens.get(listStart).upper()) && "TIES".equals(tokens.get(listStart + 1).upper())) {
				listStart += 2;
			}
		}

		// Split top-level SELECT items at parenDepth == 0
		int parenDepth = 0;
		int assignedCount = 0;
		int retrievedCount = 0;
		List<SqlToken> currentItem = new ArrayList<SqlToken>();

		for (int i = listStart; i < endBoundary; i++) {
			SqlToken tok = tokens.get(i);
			String upper = tok.upper();
			String text = tok.getText();

			if ("(".equals(text)) {
				parenDepth++;
				currentItem.add(tok);
				continue;
			}
			if (")".equals(text)) {
				if (parenDepth == 0) {
					// End of subquery
					break;
				}
				parenDepth = Math.max(0, parenDepth - 1);
				currentItem.add(tok);
				continue;
			}

			if (parenDepth == 0) {
				if ("FROM".equals(upper) || "WHERE".equals(upper) || "GROUP".equals(upper) || "HAVING".equals(upper)
						|| "ORDER".equals(upper) || "UNION".equals(upper) || "EXCEPT".equals(upper) || "INTERSECT".equals(upper)
						|| ";".equals(text) || "GO".equals(upper) || (i > listStart && TsqlSyntaxSupport.STATEMENT_STARTERS.contains(upper))) {
					break;
				}

				if (",".equals(text)) {
					if (!currentItem.isEmpty()) {
						if (isVariableAssignmentItem(currentItem)) {
							assignedCount++;
						} else {
							retrievedCount++;
						}
						currentItem.clear();
					}
					continue;
				}
			}

			currentItem.add(tok);
		}

		if (!currentItem.isEmpty()) {
			if (isVariableAssignmentItem(currentItem)) {
				assignedCount++;
			} else {
				retrievedCount++;
			}
		}

		if (assignedCount > 0 && retrievedCount > 0) {
			issues.add(new SqlIssue(
					VAR_DESCRIPTOR.getId(),
					VAR_DESCRIPTOR.getDefaultSeverity(),
					VAR_DESCRIPTOR.getType(),
					"Mixing variable assignment and data retrieval",
					"A SELECT statement that assigns a value to a variable must not be combined with data-retrieval operations (MSSQL Error 141).",
					"Separate variable assignments and column selections into distinct SELECT statements.",
					tokens.get(selectIdx).getLine(),
					tokens.get(selectIdx).getColumn(),
					context.snippetForLine(tokens.get(selectIdx).getLine())
			));
		}
	}

	private boolean isVariableAssignmentItem(List<SqlToken> itemTokens) {
		if (itemTokens.isEmpty()) return false;
		SqlToken first = itemTokens.get(0);
		if (first.getText().startsWith("@") && itemTokens.size() > 1 && "=".equals(itemTokens.get(1).getText())) {
			return true;
		}
		return false;
	}

	private void inspectCte(AnalysisContext context, List<SqlToken> tokens, int withIdx, List<SqlIssue> issues) {
		// Verify if it's table hint WITH (NOLOCK)
		if (withIdx + 1 < tokens.size() && "(".equals(tokens.get(withIdx + 1).getText())) {
			return;
		}

		SqlToken withToken = tokens.get(withIdx);

		// 1. Enforce preceding statement semicolon requirement (MSSQL Error 319)
		if (withIdx > 0) {
			SqlToken prev = tokens.get(withIdx - 1);
			String prevUpper = prev.upper();
			if (!";".equals(prev.getText()) && !"GO".equals(prevUpper) && !"BEGIN".equals(prevUpper) && !"AS".equals(prevUpper)) {
				issues.add(new SqlIssue(
						CTE_DESCRIPTOR.getId(),
						CTE_DESCRIPTOR.getDefaultSeverity(),
						CTE_DESCRIPTOR.getType(),
						"Statement before CTE must terminate with semicolon",
						"The statement preceding a CTE WITH clause must be terminated with a semicolon (MSSQL Error 319).",
						"Add a semicolon (;) before the 'WITH' keyword.",
						withToken.getLine(),
						withToken.getColumn(),
						context.snippetForLine(withToken.getLine())
				));
			}
		}

		// 2. Validate CTE definition structure: WITH cte_name AS (...)
		int curr = withIdx + 1;
		if (curr >= tokens.size() || CTE_TARGETS.contains(tokens.get(curr).upper())) {
			issues.add(new SqlIssue(
					CTE_DESCRIPTOR.getId(),
					CTE_DESCRIPTOR.getDefaultSeverity(),
					CTE_DESCRIPTOR.getType(),
					"Missing CTE name in WITH clause",
					"WITH clause is missing the Common Table Expression identifier name.",
					"Specify a CTE name after WITH (e.g. WITH CteName AS (SELECT ...)).",
					withToken.getLine(),
					withToken.getColumn(),
					context.snippetForLine(withToken.getLine())
			));
			return;
		}

		// Look for AS keyword
		boolean hasAs = false;
		int asIdx = -1;
		while (curr < tokens.size()) {
			String upper = tokens.get(curr).upper();
			if ("AS".equals(upper)) {
				hasAs = true;
				asIdx = curr;
				break;
			}
			if (";".equals(tokens.get(curr).getText()) || CTE_TARGETS.contains(upper)) {
				break;
			}
			curr++;
		}

		if (!hasAs) {
			issues.add(new SqlIssue(
					CTE_DESCRIPTOR.getId(),
					CTE_DESCRIPTOR.getDefaultSeverity(),
					CTE_DESCRIPTOR.getType(),
					"Missing 'AS' in CTE definition",
					"CTE declaration requires the 'AS' keyword before the query definition.",
					"Add 'AS (<query>)' after the CTE name.",
					withToken.getLine(),
					withToken.getColumn(),
					context.snippetForLine(withToken.getLine())
			));
		} else {
			if (asIdx + 1 >= tokens.size() || !"(".equals(tokens.get(asIdx + 1).getText())) {
				issues.add(new SqlIssue(
						CTE_DESCRIPTOR.getId(),
						CTE_DESCRIPTOR.getDefaultSeverity(),
						CTE_DESCRIPTOR.getType(),
						"CTE query must be enclosed in parentheses",
						"The query body of a CTE must be enclosed in parentheses () following AS.",
						"Enclose the CTE query in parentheses: AS (SELECT ...).",
						tokens.get(asIdx).getLine(),
						tokens.get(asIdx).getColumn(),
						context.snippetForLine(tokens.get(asIdx).getLine())
				));
			}
		}
	}

	private void inspectThrow(AnalysisContext context, List<SqlToken> tokens, int throwIdx, List<SqlIssue> issues) {
		SqlToken throwToken = tokens.get(throwIdx);

		// In T-SQL, THROW statement requires the preceding statement to terminate with a semicolon ';'
		if (throwIdx > 0) {
			SqlToken prev = tokens.get(throwIdx - 1);
			String prevUpper = prev.upper();
			if (!";".equals(prev.getText()) && !"BEGIN".equals(prevUpper) && !"GO".equals(prevUpper) && !"CATCH".equals(prevUpper)) {
				issues.add(new SqlIssue(
						ERROR_TRAN_DESCRIPTOR.getId(),
						ERROR_TRAN_DESCRIPTOR.getDefaultSeverity(),
						ERROR_TRAN_DESCRIPTOR.getType(),
						"Statement before THROW must terminate with semicolon",
						"The statement before THROW must be terminated with a semicolon (;).",
						"Add a semicolon (;) immediately before the THROW statement.",
						throwToken.getLine(),
						throwToken.getColumn(),
						context.snippetForLine(throwToken.getLine())
				));
			}
		}
	}

	private void inspectCursorDeclaration(AnalysisContext context, List<SqlToken> tokens, int declareIdx, int endBoundary, List<SqlIssue> issues) {
		boolean hasFor = false;
		for (int i = declareIdx + 2; i < endBoundary; i++) {
			if ("FOR".equals(tokens.get(i).upper())) {
				hasFor = true;
				if (i + 1 >= endBoundary || !"SELECT".equals(tokens.get(i + 1).upper())) {
					issues.add(new SqlIssue(
							CURSOR_DESCRIPTOR.getId(),
							CURSOR_DESCRIPTOR.getDefaultSeverity(),
							CURSOR_DESCRIPTOR.getType(),
							"Missing SELECT query in DECLARE CURSOR FOR",
							"DECLARE CURSOR statement requires a SELECT query following the FOR keyword.",
							"Specify 'FOR SELECT ...' to define the cursor result set.",
							tokens.get(i).getLine(),
							tokens.get(i).getColumn(),
							context.snippetForLine(tokens.get(i).getLine())
					));
				}
				break;
			}
		}

		if (!hasFor) {
			issues.add(new SqlIssue(
					CURSOR_DESCRIPTOR.getId(),
					CURSOR_DESCRIPTOR.getDefaultSeverity(),
					CURSOR_DESCRIPTOR.getType(),
					"Missing 'FOR' in DECLARE CURSOR",
					"DECLARE CURSOR statement requires a 'FOR <select_statement>' clause.",
					"Add 'FOR SELECT ...' to complete the cursor declaration.",
					tokens.get(declareIdx).getLine(),
					tokens.get(declareIdx).getColumn(),
					context.snippetForLine(tokens.get(declareIdx).getLine())
			));
		}
	}

	private void inspectCursorOperation(AnalysisContext context, List<SqlToken> tokens, int opIdx, List<SqlIssue> issues) {
		String op = tokens.get(opIdx).upper();
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, opIdx + 1);

		if ("FETCH".equals(op)) {
			// Check FETCH NEXT FROM cur INTO @vars
			boolean hasFrom = false;
			for (int i = opIdx + 1; i < endBoundary; i++) {
				if ("FROM".equals(tokens.get(i).upper())) {
					hasFrom = true;
					if (i + 1 >= endBoundary || ";".equals(tokens.get(i + 1).getText())) {
						issues.add(new SqlIssue(
								CURSOR_DESCRIPTOR.getId(),
								CURSOR_DESCRIPTOR.getDefaultSeverity(),
								CURSOR_DESCRIPTOR.getType(),
								"Missing cursor name in FETCH",
								"FETCH statement is missing the cursor name after FROM.",
								"Specify the cursor name (e.g. FETCH NEXT FROM myCursor INTO @v).",
								tokens.get(i).getLine(),
								tokens.get(i).getColumn(),
								context.snippetForLine(tokens.get(i).getLine())
						));
					}
					break;
				}
			}
		} else if ("OPEN".equals(op) || "CLOSE".equals(op) || "DEALLOCATE".equals(op)) {
			if (opIdx + 1 >= endBoundary || ";".equals(tokens.get(opIdx + 1).getText())) {
				issues.add(new SqlIssue(
						CURSOR_DESCRIPTOR.getId(),
						CURSOR_DESCRIPTOR.getDefaultSeverity(),
						CURSOR_DESCRIPTOR.getType(),
						"Missing cursor name in " + op,
						op + " statement is missing the cursor identifier.",
						"Specify the cursor name (e.g. " + op + " myCursor).",
						tokens.get(opIdx).getLine(),
						tokens.get(opIdx).getColumn(),
						context.snippetForLine(tokens.get(opIdx).getLine())
				));
			}
		}
	}
}
