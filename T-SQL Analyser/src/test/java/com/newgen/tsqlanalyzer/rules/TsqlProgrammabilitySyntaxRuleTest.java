package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class TsqlProgrammabilitySyntaxRuleTest {

	private final TsqlProgrammabilitySyntaxRule rule = new TsqlProgrammabilitySyntaxRule();

	@Test
	void detectsCreateProcedureMissingName() {
		String sql = "CREATE PROCEDURE AS BEGIN SELECT 1; END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing procedure name");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
	}

	@Test
	void detectsCreateProcedureMissingAs() {
		String sql = "CREATE PROCEDURE dbo.usp_Test @id INT BEGIN SELECT @id; END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing AS keyword in PROCEDURE");
	}

	@Test
	void detectsProcedureParameterMissingType() {
		String sql = "CREATE PROCEDURE dbo.usp_Test @id, @name VARCHAR(50) AS BEGIN SELECT 1; END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing data type for parameter");
	}

	@Test
	void detectsCreateFunctionMissingReturns() {
		String sql = "CREATE FUNCTION dbo.fn_Test(@id INT) AS BEGIN RETURN @id; END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing RETURNS clause in FUNCTION");
	}

	@Test
	void detectsFunctionModifyingBaseTable() {
		String sql = "CREATE FUNCTION dbo.fn_SideEffect() RETURNS INT AS BEGIN\n"
				+ "    INSERT INTO dbo.Customer (Id) VALUES (1);\n"
				+ "    RETURN 1;\n"
				+ "END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Disallowed side-effecting DML in FUNCTION");
	}

	@Test
	void detectsFunctionMissingReturn() {
		String sql = "CREATE FUNCTION dbo.fn_NoReturn() RETURNS INT AS BEGIN\n"
				+ "    DECLARE @x INT = 1;\n"
				+ "END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing RETURN statement in FUNCTION");
	}

	@Test
	void validProcedureAndFunctionPassCleanly() {
		String sql = "CREATE OR ALTER PROCEDURE dbo.usp_GetCustomer @id INT, @name VARCHAR(50) = NULL OUTPUT AS\n"
				+ "BEGIN\n"
				+ "    SET NOCOUNT ON;\n"
				+ "    SELECT Id, Name FROM dbo.Customer WHERE Id = @id;\n"
				+ "END\n"
				+ "GO\n"
				+ "CREATE FUNCTION dbo.fn_GetDiscount(@amount DECIMAL(18,2)) RETURNS DECIMAL(18,2) AS\n"
				+ "BEGIN\n"
				+ "    RETURN @amount * 0.10;\n"
				+ "END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}
}
