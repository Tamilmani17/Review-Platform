package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.model.AnalysisResult;

class CommentLineRuleTest {

	private final SqlAnalyzerEngine engine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());

	@Test
	void detectsFullLineComments() {

		String sql = "SELECT Id FROM dbo.Customer;\n" + "-- legacy query\n" + "/* block comment line */\n"
				+ "UPDATE dbo.Customer SET Active = 1 WHERE Id = @id;";

		AnalysisResult result = engine.analyze("comments.sql", sql);

		Set<String> ruleIds = result.getIssues().stream().map(issue -> issue.getRuleId()).collect(Collectors.toSet());

		assertThat(ruleIds).contains("TSA-MAINT-003");
	}

	@Test
	void detectsCommentedOutSql() {

		String sql = "SELECT Id FROM dbo.Customer;\n" + "-- SELECT * FROM dbo.Customer\n"
				+ "-- UPDATE dbo.Customer SET Active = 0\n" + "-- just a note\n"
				+ "UPDATE dbo.Customer SET Active = 1 WHERE Id = @id;";

		AnalysisResult result = engine.analyze("commented-sql.sql", sql);

		long commentedOutIssues = result.getIssues().stream().filter(issue -> "TSA-MAINT-004".equals(issue.getRuleId()))
				.count();

		assertThat(commentedOutIssues).isEqualTo(2);
	}

	@Test
	void doesNotFlagSqlKeywordsInsideStringLiterals() {

		String sql = "SELECT Note FROM dbo.Customer WHERE Note = '-- SELECT * FROM dbo.Customer';";

		AnalysisResult result = engine.analyze("literal.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-MAINT-004".equals(issue.getRuleId()));
	}
}
