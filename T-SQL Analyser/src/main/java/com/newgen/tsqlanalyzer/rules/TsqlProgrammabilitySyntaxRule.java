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

public final class TsqlProgrammabilitySyntaxRule implements SqlRule {

	private static final RuleDescriptor PROC_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-030",
			"Stored Procedure Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates CREATE/ALTER PROCEDURE syntax, parameter declarations, data types, and AS keyword."
	);

	private static final RuleDescriptor FUNC_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-031",
			"Function Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates CREATE/ALTER FUNCTION syntax, parameter definitions, mandatory RETURNS clause, and function body rules."
	);

	private static final RuleDescriptor EXEC_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-032",
			"EXECUTE Statement Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates EXEC/EXECUTE invocation syntax and parameter formats."
	);

	private static final Set<String> DISALLOWED_IN_FUNCTION = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"INSERT", "UPDATE", "DELETE", "MERGE", "TRUNCATE"
	)));

	@Override
	public RuleDescriptor descriptor() {
		return PROC_DESCRIPTOR;
	}

	@Override
	public List<RuleDescriptor> descriptors() {
		return Arrays.asList(PROC_DESCRIPTOR, FUNC_DESCRIPTOR, EXEC_DESCRIPTOR);
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			if ("CREATE".equals(upper) || "ALTER".equals(upper)) {
				int kindIdx = i + 1;
				if (kindIdx + 1 < tokens.size() && "OR".equals(tokens.get(kindIdx).upper()) && "ALTER".equals(tokens.get(kindIdx + 1).upper())) {
					kindIdx += 2;
				}
				if (kindIdx >= tokens.size()) continue;

				String kind = tokens.get(kindIdx).upper();
				if ("PROC".equals(kind) || "PROCEDURE".equals(kind)) {
					inspectProcedure(context, tokens, i, kindIdx, issues);
				} else if ("FUNCTION".equals(kind)) {
					inspectFunction(context, tokens, i, kindIdx, issues);
				}
			} else if ("EXEC".equals(upper) || "EXECUTE".equals(upper)) {
				inspectExec(context, tokens, i, issues);
			}
		}

		return issues;
	}

	private void inspectProcedure(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int procKeywordIdx, List<SqlIssue> issues) {
		int endBoundary = tokens.size();

		int nameIdx = procKeywordIdx + 1;
		if (nameIdx >= endBoundary || "AS".equals(tokens.get(nameIdx).upper()) || tokens.get(nameIdx).getText().startsWith("@")) {
			issues.add(new SqlIssue(
					PROC_DESCRIPTOR.getId(),
					PROC_DESCRIPTOR.getDefaultSeverity(),
					PROC_DESCRIPTOR.getType(),
					"Missing procedure name in CREATE/ALTER PROCEDURE",
					"Stored procedure declaration is missing the procedure name.",
					"Specify the procedure name (e.g. CREATE PROCEDURE dbo.usp_ProcessOrder ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		// Find AS keyword
		int asIdx = -1;
		int parenDepth = 0;
		for (int i = nameIdx + 1; i < endBoundary; i++) {
			SqlToken tok = tokens.get(i);
			String upper = tok.upper();
			if ("(".equals(tok.getText())) {
				parenDepth++;
			} else if (")".equals(tok.getText())) {
				parenDepth = Math.max(0, parenDepth - 1);
			} else if (parenDepth == 0 && "AS".equals(upper)) {
				asIdx = i;
				break;
			}
		}

		if (asIdx == -1) {
			issues.add(new SqlIssue(
					PROC_DESCRIPTOR.getId(),
					PROC_DESCRIPTOR.getDefaultSeverity(),
					PROC_DESCRIPTOR.getType(),
					"Missing AS keyword in PROCEDURE definition",
					"Procedure definition must contain the 'AS' keyword before the procedure body.",
					"Add 'AS' after the parameter list (e.g. CREATE PROCEDURE dbo.p @id INT AS BEGIN ... END).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		} else {
			// Validate parameters between nameIdx and asIdx
			inspectParameters(context, tokens, nameIdx + 1, asIdx, PROC_DESCRIPTOR, issues);
		}
	}

	private void inspectFunction(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int funcKeywordIdx, List<SqlIssue> issues) {
		int endBoundary = tokens.size();

		int nameIdx = funcKeywordIdx + 1;
		if (nameIdx >= endBoundary || "(".equals(tokens.get(nameIdx).getText()) || "RETURNS".equals(tokens.get(nameIdx).upper())) {
			issues.add(new SqlIssue(
					FUNC_DESCRIPTOR.getId(),
					FUNC_DESCRIPTOR.getDefaultSeverity(),
					FUNC_DESCRIPTOR.getType(),
					"Missing function name in CREATE/ALTER FUNCTION",
					"Function declaration is missing the function name.",
					"Specify the function name (e.g. CREATE FUNCTION dbo.fn_CalculateTax ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		// Look for RETURNS keyword
		int returnsIdx = -1;
		int asIdx = -1;
		int parenDepth = 0;

		for (int i = nameIdx + 1; i < endBoundary; i++) {
			SqlToken tok = tokens.get(i);
			String upper = tok.upper();
			if ("(".equals(tok.getText())) {
				parenDepth++;
			} else if (")".equals(tok.getText())) {
				parenDepth = Math.max(0, parenDepth - 1);
			} else if (parenDepth == 0) {
				if ("RETURNS".equals(upper)) {
					returnsIdx = i;
				} else if ("AS".equals(upper)) {
					asIdx = i;
					break;
				}
			}
		}

		if (returnsIdx == -1) {
			issues.add(new SqlIssue(
					FUNC_DESCRIPTOR.getId(),
					FUNC_DESCRIPTOR.getDefaultSeverity(),
					FUNC_DESCRIPTOR.getType(),
					"Missing RETURNS clause in FUNCTION",
					"A SQL Server user-defined function must contain a 'RETURNS <data_type|TABLE>' clause.",
					"Specify the return type with 'RETURNS <type>' (e.g. RETURNS INT, RETURNS TABLE, or RETURNS @tbl TABLE (...)).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		}

		if (asIdx == -1) {
			issues.add(new SqlIssue(
					FUNC_DESCRIPTOR.getId(),
					FUNC_DESCRIPTOR.getDefaultSeverity(),
					FUNC_DESCRIPTOR.getType(),
					"Missing AS keyword in FUNCTION definition",
					"Function definition must contain the 'AS' keyword before the body.",
					"Add 'AS' before the function return expression or BEGIN...END block.",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		} else {
			// Validate function body: Functions cannot perform side-effecting DML to permanent tables
			inspectFunctionBody(context, tokens, asIdx + 1, endBoundary, issues);
		}
	}

	private void inspectFunctionBody(AnalysisContext context, List<SqlToken> tokens, int bodyStart, int endBoundary, List<SqlIssue> issues) {
		boolean hasReturn = false;

		for (int i = bodyStart; i < endBoundary; i++) {
			SqlToken tok = tokens.get(i);
			String upper = tok.upper();

			if ("RETURN".equals(upper)) {
				hasReturn = true;
			}

			// Check for side-effecting DML on base tables
			if (DISALLOWED_IN_FUNCTION.contains(upper)) {
				// Check if targeting a permanent table (not a @table_variable)
				int target = i + 1;
				if (target < endBoundary && "INTO".equals(tokens.get(target).upper())) {
					target++;
				}
				if (target < endBoundary && !tokens.get(target).getText().startsWith("@")) {
					issues.add(new SqlIssue(
							FUNC_DESCRIPTOR.getId(),
							FUNC_DESCRIPTOR.getDefaultSeverity(),
							FUNC_DESCRIPTOR.getType(),
							"Disallowed side-effecting DML in FUNCTION",
							"User-defined functions cannot perform " + upper + " operations on permanent database tables.",
							"Only table variables (@var) can be modified inside a function, or convert this to a Stored Procedure.",
							tok.getLine(),
							tok.getColumn(),
							context.snippetForLine(tok.getLine())
					));
				}
			}
		}

		if (!hasReturn) {
			issues.add(new SqlIssue(
					FUNC_DESCRIPTOR.getId(),
					FUNC_DESCRIPTOR.getDefaultSeverity(),
					FUNC_DESCRIPTOR.getType(),
					"Missing RETURN statement in FUNCTION",
					"A user-defined function must contain at least one RETURN statement.",
					"Add a 'RETURN <expression>;' statement inside the function body.",
					tokens.get(bodyStart).getLine(),
					tokens.get(bodyStart).getColumn(),
					context.snippetForLine(tokens.get(bodyStart).getLine())
			));
		}
	}

	private void inspectParameters(AnalysisContext context, List<SqlToken> tokens, int startIdx, int endIdx, RuleDescriptor descriptor, List<SqlIssue> issues) {
		for (int i = startIdx; i < endIdx; i++) {
			SqlToken tok = tokens.get(i);
			String text = tok.getText();

			if (text.startsWith("@")) {
				// Look for parameter type
				if (i + 1 >= endIdx || ",".equals(tokens.get(i + 1).getText()) || "=".equals(tokens.get(i + 1).getText()) || "AS".equals(tokens.get(i + 1).upper())) {
					issues.add(new SqlIssue(
							descriptor.getId(),
							descriptor.getDefaultSeverity(),
							descriptor.getType(),
							"Missing data type for parameter " + text,
							"Parameter " + text + " is missing its data type declaration.",
							"Specify the parameter data type (e.g. " + text + " INT or " + text + " VARCHAR(50)).",
							tok.getLine(),
							tok.getColumn(),
							context.snippetForLine(tok.getLine())
					));
				}
			}
		}
	}

	private void inspectExec(AnalysisContext context, List<SqlToken> tokens, int execIdx, List<SqlIssue> issues) {
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, execIdx + 1);

		if (execIdx + 1 >= endBoundary || ";".equals(tokens.get(execIdx + 1).getText())) {
			issues.add(new SqlIssue(
					EXEC_DESCRIPTOR.getId(),
					EXEC_DESCRIPTOR.getDefaultSeverity(),
					EXEC_DESCRIPTOR.getType(),
					"Missing procedure name in EXEC statement",
					"EXEC statement is missing the procedure name or dynamic SQL command.",
					"Specify the procedure name or dynamic SQL string (e.g. EXEC dbo.myProc or EXEC(@sql)).",
					tokens.get(execIdx).getLine(),
					tokens.get(execIdx).getColumn(),
					context.snippetForLine(tokens.get(execIdx).getLine())
			));
		}
	}
}
