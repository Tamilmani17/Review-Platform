package com.newgen.propertyanalyzer.detector;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import com.newgen.propertyanalyzer.detector.DetectionResult.Confidence;
import com.newgen.propertyanalyzer.model.PropertyEntry;

/**
 * Heuristic detector for identifying SQL statements within property values and keys.
 */
public final class SqlPropertyDetector {

	private static final Set<String> KEY_SQL_MARKERS = new HashSet<String>(Arrays.asList(
			"sql", "query", "select", "update", "delete", "insert", "statement", "nativequery",
			"namedquery", "proc", "procedure", "dml", "ddl", "script", "find", "search", "count", "fetch"
	));

	// Standard SQL statement start patterns
	private static final Pattern SQL_START_PATTERN = Pattern.compile(
			"(?is)^\\s*(?:WITH\\s+[A-Za-z0-9_#$@\\[\\]\\.]+\\s+AS\\s*\\(|SELECT\\b|INSERT\\s+INTO\\b|UPDATE\\b|DELETE\\s+FROM\\b|MERGE\\s+INTO\\b|EXEC(?:UTE)?\\b|CREATE\\s+(?:TABLE|INDEX|VIEW|PROC|PROCEDURE|TRIGGER|SCHEMA)|ALTER\\s+(?:TABLE|VIEW|PROC|PROCEDURE)|DROP\\s+(?:TABLE|VIEW|PROC|PROCEDURE|INDEX)|TRUNCATE\\s+TABLE|CALL\\b)"
	);

	// Multi-clause query patterns (e.g. SELECT ... FROM ..., UPDATE ... SET ..., DELETE FROM ...)
	private static final Pattern SELECT_FROM_PATTERN = Pattern.compile("(?is)\\bSELECT\\b.+?\\bFROM\\b");
	private static final Pattern UPDATE_SET_PATTERN = Pattern.compile("(?is)\\bUPDATE\\b.+?\\bSET\\b");
	private static final Pattern INSERT_VALUES_PATTERN = Pattern.compile("(?is)\\bINSERT\\s+INTO\\b.+?\\b(?:VALUES|SELECT)\\b");
	private static final Pattern DELETE_FROM_PATTERN = Pattern.compile("(?is)\\bDELETE\\s+FROM\\b");

	// False positive exclusions
	private static final Pattern JDBC_URL_PATTERN = Pattern.compile("(?i)^jdbc:[a-z0-9_]+:.*");
	private static final Pattern HTTP_URL_PATTERN = Pattern.compile("(?i)^https?://.*");
	private static final Pattern CRON_PATTERN = Pattern.compile("^[0-9\\*\\?,\\-/LW#]+\\s+[0-9\\*\\?,\\-/LW#]+\\s+[0-9\\*\\?,\\-/LW#]+.*");
	private static final Pattern FILE_PATH_PATTERN = Pattern.compile("^(?:[A-Za-z]:\\\\|/|[a-zA-Z0-9_-]+/[a-zA-Z0-9_-]+).*");

	public DetectionResult detect(PropertyEntry entry) {
		if (entry == null) {
			return DetectionResult.notSql("Null entry");
		}
		return detect(entry.getKey(), entry.getUnescapedValue());
	}

	public DetectionResult detect(String key, String value) {
		String trimmedValue = value == null ? "" : value.trim();
		String trimmedKey = key == null ? "" : key.trim();

		if (trimmedValue.isEmpty()) {
			return DetectionResult.notSql("Empty value");
		}

		if (isObviousNonSql(trimmedValue)) {
			return DetectionResult.notSql("Value matches non-SQL pattern (URL, path, cron, literal)");
		}

		boolean keyIndicatesSql = keySuggestsSql(trimmedKey);
		boolean valueMatchesSqlStart = SQL_START_PATTERN.matcher(trimmedValue).find();
		boolean valueHasSqlClauses = hasSqlClauses(trimmedValue);

		if (valueMatchesSqlStart && keyIndicatesSql) {
			return DetectionResult.isSql(Confidence.HIGH,
					"Strong SQL statement construct and key matches SQL/query naming conventions (" + trimmedKey + ")");
		}

		if (valueMatchesSqlStart) {
			return DetectionResult.isSql(Confidence.HIGH,
					"Value begins with standard SQL statement keyword");
		}

		if (valueHasSqlClauses && keyIndicatesSql) {
			return DetectionResult.isSql(Confidence.HIGH,
					"Value contains SQL clauses (SELECT..FROM/UPDATE..SET) and key suggests query (" + trimmedKey + ")");
		}

		if (valueHasSqlClauses) {
			return DetectionResult.isSql(Confidence.MEDIUM,
					"Value contains prominent SQL query clauses (e.g., SELECT..FROM or UPDATE..SET)");
		}

		if (keyIndicatesSql && containsSqlKeywords(trimmedValue)) {
			return DetectionResult.isSql(Confidence.MEDIUM,
					"Key explicitly indicates SQL query and value contains SQL keywords");
		}

		if (keyIndicatesSql && trimmedValue.length() > 10 && !trimmedValue.contains("://")) {
			return DetectionResult.isSql(Confidence.LOW,
					"Key name indicates query property (" + trimmedKey + ")");
		}

		return DetectionResult.notSql("Does not match SQL grammar or query key patterns");
	}

	private boolean isObviousNonSql(String value) {
		if (value.length() < 4) {
			return true;
		}

		String lower = value.toLowerCase(Locale.ROOT);
		if ("true".equals(lower) || "false".equals(lower) || "null".equals(lower) || "yes".equals(lower) || "no".equals(lower)) {
			return true;
		}

		// Numeric value
		if (value.matches("^-?\\d+(\\.\\d+)?$")) {
			return true;
		}

		// JDBC URL
		if (JDBC_URL_PATTERN.matcher(value).matches()) {
			return true;
		}

		// HTTP URL
		if (HTTP_URL_PATTERN.matcher(value).matches()) {
			return true;
		}

		// Logging pattern
		if (value.contains("%d{") || value.contains("%logger") || value.contains("%msg%n")) {
			return true;
		}

		// Single identifier / class name (e.g. org.hibernate.dialect.SQLServer2012Dialect)
		if (value.matches("^[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)+$") && !value.toUpperCase().contains("SELECT")) {
			return true;
		}

		// Cron expression
		if (CRON_PATTERN.matcher(value).matches() && value.split("\\s+").length >= 5 && !value.toUpperCase().contains("SELECT")) {
			return true;
		}

		return false;
	}

	private boolean keySuggestsSql(String key) {
		if (key == null || key.isEmpty()) {
			return false;
		}
		String lowerKey = key.toLowerCase(Locale.ROOT);
		String[] parts = lowerKey.split("[._\\-\\:]");
		for (String part : parts) {
			if (KEY_SQL_MARKERS.contains(part)) {
				return true;
			}
		}
		return lowerKey.contains("sql") || lowerKey.contains("query") || lowerKey.endsWith(".stmt");
	}

	private boolean hasSqlClauses(String value) {
		return SELECT_FROM_PATTERN.matcher(value).find()
				|| UPDATE_SET_PATTERN.matcher(value).find()
				|| INSERT_VALUES_PATTERN.matcher(value).find()
				|| DELETE_FROM_PATTERN.matcher(value).find();
	}

	private boolean containsSqlKeywords(String value) {
		String upper = value.toUpperCase(Locale.ROOT);
		int keywordHits = 0;
		if (upper.contains("SELECT")) keywordHits++;
		if (upper.contains("FROM")) keywordHits++;
		if (upper.contains("WHERE")) keywordHits++;
		if (upper.contains("JOIN")) keywordHits++;
		if (upper.contains("INSERT")) keywordHits++;
		if (upper.contains("UPDATE")) keywordHits++;
		if (upper.contains("DELETE")) keywordHits++;
		if (upper.contains("GROUP BY")) keywordHits++;
		if (upper.contains("ORDER BY")) keywordHits++;
		return keywordHits >= 2;
	}
}
