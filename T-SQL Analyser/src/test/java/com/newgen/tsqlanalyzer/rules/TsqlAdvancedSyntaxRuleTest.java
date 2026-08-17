package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class TsqlAdvancedSyntaxRuleTest {

	private final TsqlAdvancedSyntaxRule rule = new TsqlAdvancedSyntaxRule();

	@Test
	void detectsVariableMissingAtPrefix() {
		String sql = "DECLARE myVar INT = 10;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Variable name must start with '@'");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
	}

	@Test
	void detectsSetVariableMissingEquals() {
		String sql = "SET @myVar 10;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing '=' in SET variable assignment");
	}

	@Test
	void detectsMixingVariableAssignmentWithDataRetrieval() {
		String sql = "SELECT @myVar = 1, Name FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Mixing variable assignment and data retrieval");
	}

	@Test
	void detectsStatementBeforeCteMissingSemicolon() {
		String sql = "SELECT 1\nWITH MyCte AS (SELECT 2 AS val) SELECT * FROM MyCte;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Statement before CTE must terminate with semicolon");
	}

	@Test
	void detectsCteMissingAs() {
		String sql = ";WITH MyCte (SELECT 1 AS val) SELECT * FROM MyCte;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing 'AS' in CTE definition");
	}

	@Test
	void detectsThrowMissingPrecedingSemicolon() {
		String sql = "SELECT 1\nTHROW 50000, 'Error message', 1;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Statement before THROW must terminate with semicolon");
	}

	@Test
	void detectsDeclareCursorMissingFor() {
		String sql = "DECLARE cur CURSOR;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing 'FOR' in DECLARE CURSOR");
	}

	@Test
	void selectVariableAssignmentsWithoutMixingPassCleanly() {
		String sql = "SELECT @CORTEX_TOT_THRGPUT_12MNTH = SUM(CORTEX_TOT_THRGPUT_12MNTH) \n"
				+ "FROM (\n"
				+ "    SELECT CAST(REPLACE(IIF(TOT_THRGPUT_12MNTH = '', '0', TOT_THRGPUT_12MNTH), ',', '') AS decimal(18,2)) AS CORTEX_TOT_THRGPUT_12MNTH \n"
				+ "    FROM NG_POS_STMTDATA_CORTEX_DETAIL WITH (NOLOCK) WHERE WI_NAME = @WI_NAME\n"
				+ "    UNION\n"
				+ "    SELECT CAST(REPLACE(IIF(TOT_THRGPUT_12MNTH = '', '0', TOT_THRGPUT_12MNTH), ',', '') AS decimal(18,2)) AS CORTEX_TOT_THRGPUT_12MNTH \n"
				+ "    FROM NG_POS_STMTDATA_OTHER_DETAIL WITH (NOLOCK) WHERE WI_NAME = @WI_NAME\n"
				+ ") a;\n"
				+ "SELECT TOP 1 @x = Id FROM dbo.Customer;\n"
				+ "SELECT @a = 1, @b = 2;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}

	@Test
	void validAdvancedConstructsPassCleanly() {
		String sql = "DECLARE @x INT = 1;\n"
				+ "SET @x = 2;\n"
				+ "SELECT @x = Count(*) FROM dbo.Customer;\n"
				+ ";WITH MyCte AS (SELECT Id FROM dbo.Customer) SELECT * FROM MyCte;\n"
				+ "DECLARE cur CURSOR FOR SELECT Id FROM dbo.Customer;\n"
				+ "OPEN cur;\n"
				+ "FETCH NEXT FROM cur INTO @x;\n"
				+ "CLOSE cur;\n"
				+ "DEALLOCATE cur;\n"
				+ ";THROW 50000, 'Error', 1;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}
}
