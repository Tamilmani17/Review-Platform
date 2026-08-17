package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class TsqlLexicalSyntaxRuleTest {

	private final TsqlLexicalSyntaxRule rule = new TsqlLexicalSyntaxRule();

	@Test
	void detectsUnclosedStringLiteral() {
		String sql = "SELECT * FROM dbo.Customer WHERE Name = 'John Doe";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Unclosed string literal");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
		assertThat(issues.get(0).getLine()).isEqualTo(1);
	}

	@Test
	void detectsUnclosedBlockComment() {
		String sql = "/* This is a comment\nSELECT * FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Unclosed block comment");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
	}

	@Test
	void detectsUnclosedBracketIdentifier() {
		String sql = "SELECT [CustomerName FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Unclosed bracket identifier");
	}

	@Test
	void detectsMismatchedParentheses() {
		String sql = "SELECT Id FROM dbo.Customer WHERE (Id = 1;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Unclosed parenthesis");
	}

	@Test
	void detectsUnexpectedClosingParenthesis() {
		String sql = "SELECT Id FROM dbo.Customer WHERE Id = 1);";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Unexpected closing parenthesis");
	}

	@Test
	void validDelimitersPassCleanly() {
		String sql = "/* comment */ SELECT [Id], 'Hello ''world''' FROM dbo.Customer WHERE (Id = 1);";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}
}
