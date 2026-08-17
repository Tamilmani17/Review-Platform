package com.newgen.tsqlanalyzer.core;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.model.AnalysisResult;
import com.newgen.tsqlanalyzer.model.SqlObjectType;

class GoBatchAnalysisTest {

	private final SqlAnalyzerEngine engine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());

	@Test
	void classifiesBatchesAndKeepsOriginalIssueLines() {
		String sql = "CREATE OR ALTER PROCEDURE dbo.First AS SELECT Id FROM dbo.Customer;\nGO\n"
				+ "CREATE OR ALTER VIEW dbo.CustomerView AS SELECT * FROM dbo.Customer;";

		AnalysisResult result = engine.analyze("objects.sql", sql);

		assertThat(result.getObjectType()).isEqualTo(SqlObjectType.MIXED);
		assertThat(result.getBatches()).hasSize(2);
		assertThat(result.getBatches().get(0).getObjectType()).isEqualTo(SqlObjectType.PROCEDURE);
		assertThat(result.getBatches().get(1).getObjectType()).isEqualTo(SqlObjectType.VIEW);
		assertThat(result.getIssues()).filteredOn(issue -> "TSA-PERF-003".equals(issue.getRuleId())).singleElement()
				.satisfies(issue -> assertThat(issue.getLine()).isEqualTo(3));
	}

	@Test
	void doesNotSplitGoInsideLiteralsOrComments() {
		String sql = "SELECT 'GO' AS label;\n-- GO\n/* GO */\nGO\nSELECT Id FROM dbo.Customer;";

		AnalysisResult result = engine.analyze("batches.sql", sql);

		assertThat(result.getBatches()).hasSize(2);
		assertThat(result.getBatches().get(0).getStartLine()).isEqualTo(1);
		assertThat(result.getBatches().get(1).getStartLine()).isEqualTo(5);
	}

	@Test
	void handlesGoAfterMultiLineComments() {
		String sql = "/* deployment notes\nGO\n*/\nSELECT Id FROM dbo.Customer;\nGO\nSELECT Id FROM dbo.Customer;";

		AnalysisResult result = engine.analyze("comments-and-batches.sql", sql);

		assertThat(result.getBatches()).hasSize(2);
		assertThat(result.getBatches().get(0).getStartLine()).isEqualTo(1);
		assertThat(result.getBatches().get(1).getStartLine()).isEqualTo(6);
	}
}
