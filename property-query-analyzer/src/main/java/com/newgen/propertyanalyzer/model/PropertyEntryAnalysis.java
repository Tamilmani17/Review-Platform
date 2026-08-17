package com.newgen.propertyanalyzer.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.newgen.propertyanalyzer.detector.DetectionResult.Confidence;
import com.newgen.tsqlanalyzer.model.AnalysisResult;

public final class PropertyEntryAnalysis {

	private final String section;
	private final String key;
	private final int startLine;
	private final int endLine;
	private final boolean sql;
	private final Confidence confidence;
	private final String detectionReason;
	private final String rawValue;
	private final String sqlText;
	private final AnalysisResult sqlAnalysis;
	private final List<PropertyIssue> issues;
	private final boolean qualityGatePassed;

	public PropertyEntryAnalysis(String key, int startLine, int endLine, boolean sql, Confidence confidence,
			String detectionReason, String rawValue, String sqlText, AnalysisResult sqlAnalysis,
			List<PropertyIssue> issues, boolean qualityGatePassed) {
		this("", key, startLine, endLine, sql, confidence, detectionReason, rawValue, sqlText, sqlAnalysis, issues,
				qualityGatePassed);
	}

	public PropertyEntryAnalysis(String section, String key, int startLine, int endLine, boolean sql,
			Confidence confidence, String detectionReason, String rawValue, String sqlText, AnalysisResult sqlAnalysis,
			List<PropertyIssue> issues, boolean qualityGatePassed) {
		this.section = section == null ? "" : section.trim();
		this.key = key;
		this.startLine = startLine;
		this.endLine = endLine;
		this.sql = sql;
		this.confidence = confidence;
		this.detectionReason = detectionReason;
		this.rawValue = rawValue;
		this.sqlText = sqlText;
		this.sqlAnalysis = sqlAnalysis;
		this.issues = issues == null ? Collections.<PropertyIssue>emptyList()
				: Collections.unmodifiableList(new ArrayList<PropertyIssue>(issues));
		this.qualityGatePassed = qualityGatePassed;
	}

	public static PropertyEntryAnalysis nonSql(String key, int startLine, int endLine, String rawValue, String reason) {
		return nonSql("", key, startLine, endLine, rawValue, reason);
	}

	public static PropertyEntryAnalysis nonSql(String section, String key, int startLine, int endLine, String rawValue,
			String reason) {
		return new PropertyEntryAnalysis(section, key, startLine, endLine, false, Confidence.NONE, reason, rawValue,
				null, null, Collections.<PropertyIssue>emptyList(), true);
	}

	public String getSection() {
		return section;
	}

	public String getKey() {
		return key;
	}

	public int getStartLine() {
		return startLine;
	}

	public int getEndLine() {
		return endLine;
	}

	public boolean isSql() {
		return sql;
	}

	public Confidence getConfidence() {
		return confidence;
	}

	public String getDetectionReason() {
		return detectionReason;
	}

	public String getRawValue() {
		return rawValue;
	}

	public String getSqlText() {
		return sqlText;
	}

	public AnalysisResult getSqlAnalysis() {
		return sqlAnalysis;
	}

	public List<PropertyIssue> getIssues() {
		return issues;
	}

	public boolean isQualityGatePassed() {
		return qualityGatePassed;
	}
}
