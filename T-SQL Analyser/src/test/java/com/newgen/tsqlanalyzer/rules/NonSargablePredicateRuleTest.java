package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.model.AnalysisResult;

class NonSargablePredicateRuleTest {

	private final SqlAnalyzerEngine engine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());

	@Test
	void skipsCastInSelectListAssignment() {

		String sql = "SELECT @PROFIT=CAST(PROFIT as float),@PROPOSED_PROFIT=CAST(PROPOSED_PROFIT as float),"
				+ "@CUSTOMER_CATEGORY=CUSTOMER_CATEGORY,@campaign=CAMPAIGN "
				+ "from NG_POS_APPLICATION_DATA WITH(NOLOCK) where wi_name=@WI_NAME;";

		AnalysisResult result = engine.analyze("select_cast.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-PERF-001".equals(issue.getRuleId()));
	}

	@Test
	void skipsFunctionsAppliedToVariablesInWhere() {

		String sql = "SELECT Id FROM dbo.Customer WITH (NOLOCK) WHERE wi_name = UPPER(@WI_NAME);";

		AnalysisResult result = engine.analyze("var_func.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-PERF-001".equals(issue.getRuleId()));
	}

	@Test
	void detectsFunctionAppliedToColumnInWhere() {

		String sql = "SELECT Id FROM dbo.Customer WITH (NOLOCK) WHERE UPPER(wi_name) = @WI_NAME;";

		AnalysisResult result = engine.analyze("col_func.sql", sql);

		assertThat(result.getIssues()).anyMatch(issue -> "TSA-PERF-001".equals(issue.getRuleId()));
	}

	@Test
	void detectsCastAppliedToColumnInWhere() {

		String sql = "SELECT Id FROM dbo.Customer WITH (NOLOCK) WHERE CAST(wi_name AS float) = @WI_NAME;";

		AnalysisResult result = engine.analyze("where_cast.sql", sql);

		assertThat(result.getIssues()).anyMatch(issue -> "TSA-PERF-001".equals(issue.getRuleId()));
	}

	@Test
	void detectsConvertAppliedToColumnInWhere() {

		String sql = "SELECT Id FROM dbo.Orders WITH (NOLOCK) WHERE CONVERT(VARCHAR(10), OrderDate, 120) = @date;";

		AnalysisResult result = engine.analyze("where_convert.sql", sql);

		assertThat(result.getIssues()).anyMatch(issue -> "TSA-PERF-001".equals(issue.getRuleId()));
	}

	@Test
	void detectsFunctionAppliedToColumnInJoinOn() {

		String sql = "SELECT a.Id FROM dbo.TableA a WITH (NOLOCK) "
				+ "INNER JOIN dbo.TableB b WITH (NOLOCK) ON LTRIM(a.Code) = b.Code;";

		AnalysisResult result = engine.analyze("join_func.sql", sql);

		assertThat(result.getIssues()).anyMatch(issue -> "TSA-PERF-001".equals(issue.getRuleId()));
	}

	@Test
	void doesNotCrossStatementsInMultiStatementScript() {

		String sql = "UPDATE dbo.Accounts SET Status = 'ACTIVE' WHERE wi_name = @WI_NAME;\n"
				+ "SELECT @PROFIT = CAST(PROFIT as float) FROM dbo.NG_POS_APPLICATION_DATA WITH (NOLOCK) WHERE wi_name = @WI_NAME;";

		AnalysisResult result = engine.analyze("multi_stmt.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-PERF-001".equals(issue.getRuleId()));
	}
}
