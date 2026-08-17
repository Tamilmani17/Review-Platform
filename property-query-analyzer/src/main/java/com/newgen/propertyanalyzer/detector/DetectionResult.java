package com.newgen.propertyanalyzer.detector;

public final class DetectionResult {

	public enum Confidence {
		HIGH, MEDIUM, LOW, NONE
	}

	private final boolean sql;
	private final Confidence confidence;
	private final String reason;

	public DetectionResult(boolean sql, Confidence confidence, String reason) {
		this.sql = sql;
		this.confidence = confidence;
		this.reason = reason;
	}

	public static DetectionResult notSql(String reason) {
		return new DetectionResult(false, Confidence.NONE, reason);
	}

	public static DetectionResult isSql(Confidence confidence, String reason) {
		return new DetectionResult(true, confidence, reason);
	}

	public boolean isSql() {
		return sql;
	}

	public Confidence getConfidence() {
		return confidence;
	}

	public String getReason() {
		return reason;
	}

	@Override
	public String toString() {
		return "DetectionResult{" + "sql=" + sql + ", confidence=" + confidence + ", reason='" + reason + '\'' + '}';
	}
}
