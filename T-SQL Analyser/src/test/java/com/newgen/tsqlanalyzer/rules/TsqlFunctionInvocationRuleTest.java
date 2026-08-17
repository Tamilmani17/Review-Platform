package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.model.AnalysisResult;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class TsqlFunctionInvocationRuleTest {

	private final TsqlFunctionInvocationRule rule = new TsqlFunctionInvocationRule();
	private final SqlAnalyzerEngine engine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());

	@Test
	void detectsMisspelledTryConvertInAlterTableComputedColumn() {
		String sql = "ALTER TABLE NG_POS_SIMAH_DELIQUENCIES_SUMMARY\n"
				+ "add o_150_over_num as\n"
				+ "    TRY_CONVER(NUMERIC(18,2), REPLACE(o_150_over, ',', ''))";

		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		SqlIssue issue = issues.get(0);
		assertThat(issue.getRuleId()).isEqualTo("TSA-SYN-033");
		assertThat(issue.getType()).isEqualTo(IssueType.SYNTAX_ERROR);
		assertThat(issue.getTitle()).contains("Unrecognized function or unqualified scalar UDF 'TRY_CONVER'");
		assertThat(issue.getMessage()).contains("'TRY_CONVER' is not a recognized built-in function name");
		assertThat(issue.getRecommendation()).contains("TRY_CONVERT");
		assertThat(issue.getLine()).isEqualTo(3);
	}

	@Test
	void detectsInvalidConvertFirstArgumentNotDataType() {
		String sql = "SELECT CONVERT(o_150_over, 123) FROM dbo.Summary;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Invalid data type in CONVERT");
	}

	@Test
	void detectsInvalidCastMissingAs() {
		String sql = "SELECT CAST(o_150_over, INT) FROM dbo.Summary;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing 'AS' in CAST");
	}

	@Test
	void detectsInvalidReplaceArgumentCount() {
		String sql = "SELECT REPLACE(col, ',') FROM dbo.Summary;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Invalid argument count for REPLACE");
	}

	@Test
	void fullEngineDetectsUserQueryTypoAndFailsQualityGate() {
		String sql = "ALTER TABLE NG_POS_SIMAH_DELIQUENCIES_SUMMARY\n"
				+ "add o_150_over_num as\n"
				+ "    TRY_CONVER(NUMERIC(18,2), REPLACE(o_150_over, ',', ''))";

		AnalysisResult result = engine.analyze("alter_table.sql", sql);

		assertThat(result.getIssues()).anySatisfy(issue -> {
			assertThat(issue.getRuleId()).isEqualTo("TSA-SYN-033");
			assertThat(issue.getMessage()).contains("TRY_CONVER");
			assertThat(issue.getRecommendation()).contains("TRY_CONVERT");
		});

		assertThat(result.getQualityGate().isPassed()).isFalse();
	}

	@Test
	void errorHandlingFunctionsPassCleanly() {
		String sql = "BEGIN CATCH\n"
				+ "    SELECT ERROR_NUMBER() AS ErrNum, ERROR_MESSAGE() AS ErrMsg,\n"
				+ "           ERROR_PROCEDURE() AS ErrProc, ERROR_LINE() AS ErrLine,\n"
				+ "           ERROR_SEVERITY() AS ErrSev, ERROR_STATE() AS ErrState,\n"
				+ "           XACT_STATE() AS XactState;\n"
				+ "END CATCH";

		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}

	@Test
	void userProcedureThroughputSnippetPassesAllSyntaxRulesCleanly() {
		String sql = "  -- Throughput Totals & Averages\n"
				+ "    SELECT @CORTEX_TOT_THRGPUT_12MNTH = SUM(CORTEX_TOT_THRGPUT_12MNTH) \n"
				+ "    FROM (\n"
				+ "        SELECT CAST(REPLACE(IIF(TOT_THRGPUT_12MNTH = '', '0', TOT_THRGPUT_12MNTH), ',', '') AS decimal(18,2)) AS CORTEX_TOT_THRGPUT_12MNTH \n"
				+ "        FROM NG_POS_STMTDATA_CORTEX_DETAIL WITH (NOLOCK) WHERE WI_NAME = @WI_NAME\n"
				+ "        UNION\n"
				+ "        SELECT CAST(REPLACE(IIF(TOT_THRGPUT_12MNTH = '', '0', TOT_THRGPUT_12MNTH), ',', '') AS decimal(18,2)) AS CORTEX_TOT_THRGPUT_12MNTH \n"
				+ "        FROM NG_POS_STMTDATA_OTHER_DETAIL WITH (NOLOCK) WHERE WI_NAME = @WI_NAME\n"
				+ "    ) a;";

		AnalysisResult result = engine.analyze("user_proc.sql", sql);

		assertThat(result.getIssues()).filteredOn(i -> i.getType() == IssueType.SYNTAX_ERROR).isEmpty();
	}

	@Test
	void tablesAndTempTablesFollowedByParenthesesAreNotFlaggedAsFunctions() {
		String sql = "INSERT INTO NG_POS_PQLIST_STATUS_GRID (Col1, Col2, Col3) VALUES (1, 2, 3);\n"
				+ "INSERT INTO @MonthlyThroughput (MonthDate, Col1, Col2) VALUES ('2026-01-01', 1, 2);\n"
				+ "CREATE TABLE #MyTempTable (Id INT, Name VARCHAR(50));\n"
				+ "CREATE TABLE NG_CUSTOM_TABLE (Id INT);\n"
				+ "SELECT * FROM NG_POS_STMTDATA_CORTEX_DETAIL (NOLOCK);";

		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}

	@Test
	void correctedUserQueryPassesCleanly() {
		String sql = "ALTER TABLE NG_POS_SIMAH_DELIQUENCIES_SUMMARY\n"
				+ "ADD o_150_over_num AS\n"
				+ "    TRY_CONVERT(NUMERIC(18,2), REPLACE(o_150_over, ',', ''))";

		AnalysisResult result = engine.analyze("alter_table_correct.sql", sql);

		assertThat(result.getIssues()).filteredOn(i -> i.getType() == IssueType.SYNTAX_ERROR).isEmpty();
	}
}
