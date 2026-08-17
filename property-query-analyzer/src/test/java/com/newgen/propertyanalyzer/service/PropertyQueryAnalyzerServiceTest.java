package com.newgen.propertyanalyzer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.newgen.propertyanalyzer.model.PropertyAnalysisResult;
import com.newgen.propertyanalyzer.model.PropertyEntryAnalysis;
import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.model.Severity;

class PropertyQueryAnalyzerServiceTest {

	private PropertyQueryAnalyzerService service;

	@BeforeEach
	void setUp() {
		SqlAnalyzerEngine sqlEngine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());
		service = new PropertyQueryAnalyzerService(sqlEngine);
	}

	@Test
	void analyzesPropertiesFileAndDetectsIssuesInQueries() {
		String properties = "# Configuration file with mixed properties and SQL\n"
				+ "spring.application.name = BankingPortal\n"
				+ "server.port = 8080\n"
				+ "\n"
				+ "# Query with NOLOCK missing and SELECT *\n"
				+ "customer.fetch.query = SELECT * FROM dbo.Customer WHERE LTRIM(CustomerId) = @id\n"
				+ "\n"
				+ "# Clean query with WITH (NOLOCK) and explicit columns\n"
				+ "account.balance.query = SELECT AccountId, Balance FROM dbo.Accounts WITH (NOLOCK) WHERE AccountId = @id\n"
				+ "\n"
				+ "jwt.secret = mySecretKey123\n";

		PropertyAnalysisResult result = service.analyze("banking.properties", properties);

		assertThat(result.getFileName()).isEqualTo("banking.properties");
		assertThat(result.getTotalPropertiesCount()).isEqualTo(5);
		assertThat(result.getSqlPropertiesCount()).isEqualTo(2);
		assertThat(result.getNonSqlPropertiesCount()).isEqualTo(3);
		assertThat(result.getSqlWithIssuesCount()).isEqualTo(1);
		assertThat(result.getCleanSqlCount()).isEqualTo(1);
		assertThat(result.getEntries()).hasSize(2); // Only SQL queries are included in entries list

		// Issue verification in customer.fetch.query
		PropertyEntryAnalysis customerQuery = result.getEntries().stream()
				.filter(e -> e.getKey().equals("customer.fetch.query"))
				.findFirst()
				.orElseThrow(() -> new AssertionError("customer.fetch.query not found"));

		assertThat(customerQuery.isSql()).isTrue();
		assertThat(customerQuery.getStartLine()).isEqualTo(6);
		assertThat(customerQuery.getIssues()).isNotEmpty();

		// Check line mapping for customer query issues
		assertThat(customerQuery.getIssues()).allSatisfy(issue -> {
			assertThat(issue.getPropertyKey()).isEqualTo("customer.fetch.query");
			assertThat(issue.getPropertiesFileLine()).isEqualTo(6);
		});

		// Check clean account query
		PropertyEntryAnalysis accountQuery = result.getEntries().stream()
				.filter(e -> e.getKey().equals("account.balance.query"))
				.findFirst()
				.orElseThrow(() -> new AssertionError("account.balance.query not found"));

		assertThat(accountQuery.isSql()).isTrue();
		assertThat(accountQuery.getIssues()).isEmpty();
		assertThat(accountQuery.isQualityGatePassed()).isTrue();

		// Overall summary
		assertThat(result.getSummary().getTotalIssues()).isGreaterThan(0);
	}

	@Test
	void throwsExceptionOnBlankContent() {
		assertThrows(IllegalArgumentException.class, () -> service.analyze("empty.properties", "   "));
		assertThrows(IllegalArgumentException.class, () -> service.analyze("null.properties", null));
	}
}
