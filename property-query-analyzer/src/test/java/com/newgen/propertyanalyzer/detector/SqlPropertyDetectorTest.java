package com.newgen.propertyanalyzer.detector;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.newgen.propertyanalyzer.detector.DetectionResult.Confidence;

class SqlPropertyDetectorTest {

	private final SqlPropertyDetector detector = new SqlPropertyDetector();

	@Test
	void detectsSqlStatementsStartingWithKeywords() {
		DetectionResult selectResult = detector.detect("custom.lookup", "SELECT Id, Name FROM dbo.Customer WITH (NOLOCK) WHERE Active = 1");
		assertThat(selectResult.isSql()).isTrue();
		assertThat(selectResult.getConfidence()).isEqualTo(Confidence.HIGH);

		DetectionResult insertResult = detector.detect("insert.user", "INSERT INTO dbo.AuditLog (Action, Time) VALUES ('LOGIN', GETDATE())");
		assertThat(insertResult.isSql()).isTrue();

		DetectionResult updateResult = detector.detect("update.balance", "UPDATE dbo.Accounts SET Balance = Balance + 100 WHERE Id = @id");
		assertThat(updateResult.isSql()).isTrue();

		DetectionResult deleteResult = detector.detect("cleanup.cmd", "DELETE FROM dbo.TempSessions WHERE Expired = 1");
		assertThat(deleteResult.isSql()).isTrue();

		DetectionResult withResult = detector.detect("hierarchy.cte", "WITH Tree AS (SELECT Id, ParentId FROM dbo.Dept) SELECT * FROM Tree");
		assertThat(withResult.isSql()).isTrue();
	}

	@Test
	void detectsSqlByQueryKeyNamingConventions() {
		DetectionResult result = detector.detect("find.active.users.sql", "SELECT Id FROM dbo.Users");
		assertThat(result.isSql()).isTrue();
		assertThat(result.getConfidence()).isEqualTo(Confidence.HIGH);

		DetectionResult namedQueryResult = detector.detect("app.user.namedQuery", "SELECT u.id, u.name FROM User u");
		assertThat(namedQueryResult.isSql()).isTrue();
	}

	@Test
	void rejectsNonSqlPropertiesAndFalsePositives() {
		// URLs
		DetectionResult jdbcResult = detector.detect("spring.datasource.url", "jdbc:sqlserver://localhost:1433;databaseName=TestDB");
		assertThat(jdbcResult.isSql()).isFalse();

		DetectionResult httpResult = detector.detect("external.service.endpoint", "https://api.alrajhibank.com.sa/v1/auth");
		assertThat(httpResult.isSql()).isFalse();

		// Literals & booleans
		DetectionResult boolResult = detector.detect("feature.enabled", "true");
		assertThat(boolResult.isSql()).isFalse();

		DetectionResult numResult = detector.detect("server.port", "8080");
		assertThat(numResult.isSql()).isFalse();

		// Cron
		DetectionResult cronResult = detector.detect("job.schedule.cron", "0 0/15 * * * ?");
		assertThat(cronResult.isSql()).isFalse();

		// Logging pattern
		DetectionResult logResult = detector.detect("logging.pattern.console", "%d{yyyy-MM-dd} [%thread] %-5level %logger{36} - %msg%n");
		assertThat(logResult.isSql()).isFalse();

		// Class name
		DetectionResult classResult = detector.detect("spring.jpa.database-platform", "org.hibernate.dialect.SQLServer2012Dialect");
		assertThat(classResult.isSql()).isFalse();
	}
}
