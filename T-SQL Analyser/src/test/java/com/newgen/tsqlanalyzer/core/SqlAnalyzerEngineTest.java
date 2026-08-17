package com.newgen.tsqlanalyzer.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.model.AnalysisResult;

class SqlAnalyzerEngineTest {

	private final SqlAnalyzerEngine engine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());

	@Test
	void detectsHighConfidenceSecurityReliabilityAndPerformanceIssues() {

		String sql = "CREATE OR ALTER PROCEDURE dbo.Risky @id NVARCHAR(20) AS\n" + "BEGIN\n"
				+ "SELECT * FROM dbo.Customer c\n" + "WHERE LTRIM(c.CustomerId) = @id;\n"
				+ "DECLARE @sql NVARCHAR(MAX);\n" + "SET @sql = N'SELECT * FROM dbo.Customer WHERE id=' + @id;\n"
				+ "EXEC(@sql);\n" + "UPDATE dbo.Customer SET Active = 0;\n" + "END";

		AnalysisResult result = engine.analyze("risky.sql", sql);

		Set<String> ruleIds = result.getIssues().stream().map(issue -> issue.getRuleId()).collect(Collectors.toSet());

		assertThat(ruleIds).contains("TSA-PERF-001", "TSA-PERF-003", "TSA-SEC-001", "TSA-REL-001", "TSA-REL-002",
				"TSA-MAINT-001");

		assertThat(result.getQualityGate().isPassed()).isFalse();

		assertThat(result.getSummary().getTotalIssues()).isEqualTo(result.getIssues().size());
	}

	@Test
	void ignoresRuleKeywordsInsideCommentsAndLiterals() {

		String sql = "CREATE OR ALTER PROCEDURE dbo.Safe @id INT AS\n" + "BEGIN\n" + "SET NOCOUNT ON;\n"
				+ "SELECT Id FROM dbo.Customer WITH (NOLOCK) WHERE Id = @id AND Note = 'NOLOCK CURSOR WHILE';\n"
				+ "UPDATE dbo.Customer SET LastSeen = SYSUTCDATETIME() WHERE Id = @id;\n" + "END";

		AnalysisResult result = engine.analyze("safe.sql", sql);

		assertThat(result.getIssues()).isEmpty();

		assertThat(result.getQualityGate().isPassed()).isTrue();
	}

	@Test
	void mapsFindingToOriginalLine() {

		String sql = "SELECT Id\n" + "FROM dbo.Customer\n" + "WHERE LOWER(Email) = @email;";

		AnalysisResult result = engine.analyze("line.sql", sql);

		assertThat(result.getIssues()).filteredOn(issue -> issue.getRuleId().equals("TSA-PERF-001")).singleElement()
				.satisfies(issue -> {

					assertThat(issue.getLine()).isEqualTo(3);

					assertThat(issue.getSnippet()).isEqualTo("WHERE LOWER(Email) = @email;");
				});
	}
}