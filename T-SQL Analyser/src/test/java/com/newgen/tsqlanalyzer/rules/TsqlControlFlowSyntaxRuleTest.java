package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class TsqlControlFlowSyntaxRuleTest {

	private final TsqlControlFlowSyntaxRule rule = new TsqlControlFlowSyntaxRule();

	@Test
	void detectsUnclosedBeginBlock() {
		String sql = "BEGIN\nSELECT 1;\n";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Unclosed BEGIN block");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
	}

	@Test
	void detectsOrphanEndStatement() {
		String sql = "SELECT 1;\nEND\n";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Orphan END statement");
	}

	@Test
	void detectsMismatchedTryCatch() {
		String sql = "BEGIN TRY\nSELECT 1;\nEND TRY\n-- missing BEGIN CATCH\nSELECT 2;\n";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		// Note: BEGIN TRY without matching BEGIN CATCH
		String sql2 = "BEGIN CATCH\nSELECT 2;\nEND CATCH\n";
		List<SqlIssue> issues2 = rule.inspect(new AnalysisContext(sql2));
		assertThat(issues2).isNotEmpty();
		assertThat(issues2.get(0).getTitle()).contains("BEGIN CATCH without preceding END TRY");
	}

	@Test
	void detectsCaseExpressionMissingThen() {
		String sql = "SELECT CASE WHEN Id = 1 WHEN Id = 2 THEN 'B' END FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing THEN in CASE expression");
	}

	@Test
	void detectsCaseExpressionWithoutWhen() {
		String sql = "SELECT CASE END FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("CASE expression without WHEN");
	}

	@Test
	void detectsIfWithoutCondition() {
		String sql = "IF BEGIN SELECT 1 END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing condition in IF statement");
	}

	@Test
	void validControlFlowPassesCleanly() {
		String sql = "IF @count > 0\nBEGIN\n    BEGIN TRY\n        SELECT CASE WHEN Id = 1 THEN 'A' ELSE 'B' END FROM dbo.Customer;\n    END TRY\n    BEGIN CATCH\n        THROW;\n    END CATCH\nEND";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}
}
