package com.newgen.tsqlanalyzer.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.model.ExecutionEstimate;
import com.newgen.tsqlanalyzer.model.ExecutionEstimate.LatencyTier;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class QueryCostEstimatorTest {

	private QueryCostEstimator estimator;

	@BeforeEach
	void setUp() {
		estimator = new QueryCostEstimator();
	}

	@Test
	void estimatesFastQueryForSimpleIndexedSelect() {
		String sql = "SELECT AccountId, Balance FROM dbo.Accounts WITH (NOLOCK) WHERE AccountId = @id";
		AnalysisContext context = new AnalysisContext(sql);

		ExecutionEstimate estimate = estimator.estimate(context, Collections.<SqlIssue>emptyList());

		assertThat(estimate).isNotNull();
		assertThat(estimate.getLatencyTier()).isEqualTo(LatencyTier.FAST);
		assertThat(estimate.getEstimatedMs10k()).isLessThanOrEqualTo(5);
		assertThat(estimate.getEstimatedMs100k()).isLessThan(30);
		assertThat(estimate.getEstimatedMs10m()).isLessThan(1000);
		assertThat(estimate.getSummaryLabel()).contains("@100K");
	}

	@Test
	void detectsHighLatencyForMultiJoinWithSubqueriesAndWildcards() {
		String sql = "SELECT a.ID, (SELECT city_ar FROM ng_mast_city WHERE city LIKE '%' + a.BRANCH + '%') AS branchCity "
				+ "FROM NG_POS_EXTTABLE a "
				+ "INNER JOIN NG_POS_APPLICATION_DATA b ON a.WI_NAME = b.WI_NAME "
				+ "INNER JOIN NG_POS_COMPANY_DATA c ON a.WI_NAME = c.WI_NAME "
				+ "WHERE a.WI_NAME = '$$winame$$'";

		AnalysisContext context = new AnalysisContext(sql);
		SqlIssue wildcardIssue = new SqlIssue("TSA-PERF-001", Severity.MAJOR, com.newgen.tsqlanalyzer.model.IssueType.PERFORMANCE, "Leading Wildcard",
				"Full table scan", "Use prefix", 1, 1, "LIKE '%'");

		ExecutionEstimate estimate = estimator.estimate(context, Collections.singletonList(wildcardIssue));

		assertThat(estimate.getEstimatedMs10m()).isGreaterThan(2000);
		assertThat(estimate.getBottlenecks()).isNotEmpty();
		assertThat(estimate.getBottlenecks()).anyMatch(b -> b.contains("JOIN"));
		assertThat(estimate.getBottlenecks()).anyMatch(b -> b.contains("wildcard") || b.contains("scan"));
		assertThat(estimate.getComplexityClass()).contains("Table Scan");
		assertThat(estimate.getOptimizationPotential()).contains("%");
	}

	@Test
	void doesNotTreatProcedureSelectAsSubquery() {
		String sql = "CREATE OR ALTER PROCEDURE [dbo].[NG_calculate_reapproval_scenario]( @WI_NAME NVARCHAR(61)) AS BEGIN SELECT 1 FROM NG_POS_EXTTABLE WITH (NOLOCK) WHERE PRODUCT='POS' END; GO";
		AnalysisContext context = new AnalysisContext(sql);

		ExecutionEstimate estimate = estimator.estimate(context, Collections.<SqlIssue>emptyList());

		assertThat(estimate).isNotNull();
		assertThat(estimate.getLatencyTier()).isEqualTo(LatencyTier.FAST);
		assertThat(estimate.getComplexityClass()).isEqualTo("O(log N) Indexed Seek");
		assertThat(estimate.getBottlenecks()).noneMatch(b -> b.contains("Subquery") || b.contains("Scalar SELECT"));
		assertThat(estimate.getBottlenecks()).anyMatch(b -> b.contains("No significant performance bottlenecks detected"));
	}
}
