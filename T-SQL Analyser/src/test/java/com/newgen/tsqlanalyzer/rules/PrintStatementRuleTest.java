package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.model.AnalysisResult;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class PrintStatementRuleTest {

	private SqlAnalyzerEngine engine;

	@BeforeEach
	void setUp() {
		engine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());
	}

	@Test
	void detectsAndFlagsPrintStatementsForRemoval() {
		String sql = "CREATE PROCEDURE dbo.ProcessWorkItem @WI_NAME NVARCHAR(50)\n"
				+ "AS\n"
				+ "BEGIN\n"
				+ "    SET NOCOUNT ON;\n"
				+ "    PRINT 'Starting process for ' + @WI_NAME;\n"
				+ "    SELECT 1 FROM dbo.NG_POS_EXTTABLE WITH (NOLOCK) WHERE WI_NAME = @WI_NAME;\n"
				+ "    PRINT 'Finished process';\n"
				+ "END;\n";

		AnalysisResult result = engine.analyze("proc.sql", sql);
		List<SqlIssue> printIssues = result.getIssues().stream()
				.filter(i -> "TSA-MAINT-005".equals(i.getRuleId()))
				.collect(Collectors.toList());

		assertThat(printIssues).hasSize(2);
		assertThat(printIssues.get(0).getLine()).isEqualTo(5);
		assertThat(printIssues.get(0).getTitle()).contains("PRINT statement should be removed");
		assertThat(printIssues.get(0).getRecommendation()).contains("Remove debug PRINT statements");
		assertThat(printIssues.get(1).getLine()).isEqualTo(7);

		// Check that QueryCostEstimator also identifies the PRINT bottleneck
		assertThat(result.getExecutionEstimate().getBottlenecks()).anyMatch(b -> b.contains("debug PRINT statement(s)"));
	}

	@Test
	void doesNotFlagPrintInsideCommentsOrStringLiterals() {
		String sql = "-- Please do not use print in this script\n"
				+ "/* print debugging info is disabled */\n"
				+ "SELECT 'fingerprint_value' AS PrintField FROM dbo.NG_POS_EXTTABLE WITH (NOLOCK);\n";

		AnalysisResult result = engine.analyze("clean.sql", sql);
		List<SqlIssue> printIssues = result.getIssues().stream()
				.filter(i -> "TSA-MAINT-005".equals(i.getRuleId()))
				.collect(Collectors.toList());

		assertThat(printIssues).isEmpty();
	}
}

