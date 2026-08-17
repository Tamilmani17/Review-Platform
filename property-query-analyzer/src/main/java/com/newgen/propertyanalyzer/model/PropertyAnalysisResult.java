package com.newgen.propertyanalyzer.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.newgen.propertyanalyzer.template.TemplateValidationResult;
import com.newgen.tsqlanalyzer.model.AnalysisSummary;
import com.newgen.tsqlanalyzer.model.QualityGateResult;
import com.newgen.tsqlanalyzer.model.Severity;

public final class PropertyAnalysisResult {

	private final String fileName;
	private final int totalPropertiesCount;
	private final int sqlPropertiesCount;
	private final int nonSqlPropertiesCount;
	private final int sqlWithIssuesCount;
	private final int cleanSqlCount;
	private final Instant analysisTimestamp;
	private final long durationMillis;
	private final AnalysisSummary summary;
	private final QualityGateResult qualityGate;
	private final TemplateValidationResult templateValidation;
	private final List<PropertyEntryAnalysis> entries;

	public PropertyAnalysisResult(String fileName, int totalPropertiesCount, int sqlPropertiesCount,
			int nonSqlPropertiesCount, int sqlWithIssuesCount, int cleanSqlCount, Instant analysisTimestamp,
			long durationMillis, AnalysisSummary summary, QualityGateResult qualityGate,
			List<PropertyEntryAnalysis> entries) {
		this(fileName, totalPropertiesCount, sqlPropertiesCount, nonSqlPropertiesCount, sqlWithIssuesCount,
				cleanSqlCount, analysisTimestamp, durationMillis, summary, qualityGate,
				com.newgen.propertyanalyzer.template.TemplateValidationResult.notTemplate(), entries);
	}

	public PropertyAnalysisResult(String fileName, int totalPropertiesCount, int sqlPropertiesCount,
			int nonSqlPropertiesCount, int sqlWithIssuesCount, int cleanSqlCount, Instant analysisTimestamp,
			long durationMillis, AnalysisSummary summary, QualityGateResult qualityGate,
			TemplateValidationResult templateValidation, List<PropertyEntryAnalysis> entries) {
		this.fileName = fileName == null || fileName.isEmpty() ? "application.properties" : fileName;
		this.totalPropertiesCount = totalPropertiesCount;
		this.sqlPropertiesCount = sqlPropertiesCount;
		this.nonSqlPropertiesCount = nonSqlPropertiesCount;
		this.sqlWithIssuesCount = sqlWithIssuesCount;
		this.cleanSqlCount = cleanSqlCount;
		this.analysisTimestamp = analysisTimestamp == null ? Instant.now() : analysisTimestamp;
		this.durationMillis = durationMillis;
		this.summary = summary;
		this.qualityGate = qualityGate;
		this.templateValidation = templateValidation == null
				? com.newgen.propertyanalyzer.template.TemplateValidationResult.notTemplate()
				: templateValidation;
		this.entries = entries == null ? Collections.<PropertyEntryAnalysis>emptyList()
				: Collections.unmodifiableList(new ArrayList<PropertyEntryAnalysis>(entries));
	}

	public TemplateValidationResult getTemplateValidation() {
		return templateValidation;
	}

	public String getFileName() {
		return fileName;
	}

	public int getTotalPropertiesCount() {
		return totalPropertiesCount;
	}

	public int getSqlPropertiesCount() {
		return sqlPropertiesCount;
	}

	public int getNonSqlPropertiesCount() {
		return nonSqlPropertiesCount;
	}

	public int getSqlWithIssuesCount() {
		return sqlWithIssuesCount;
	}

	public int getCleanSqlCount() {
		return cleanSqlCount;
	}

	public Instant getAnalysisTimestamp() {
		return analysisTimestamp;
	}

	public long getDurationMillis() {
		return durationMillis;
	}

	public AnalysisSummary getSummary() {
		return summary;
	}

	public QualityGateResult getQualityGate() {
		return qualityGate;
	}

	public List<PropertyEntryAnalysis> getEntries() {
		return entries;
	}

	public int getTotalEstimatedBatchMs100k() {
		int total = 0;
		for (PropertyEntryAnalysis entry : entries) {
			if (entry.isSql() && entry.getSqlAnalysis() != null && entry.getSqlAnalysis().getExecutionEstimate() != null) {
				total += entry.getSqlAnalysis().getExecutionEstimate().getEstimatedMs100k();
			}
		}
		return total;
	}

	public int getTotalEstimatedBatchMs10m() {
		int total = 0;
		for (PropertyEntryAnalysis entry : entries) {
			if (entry.isSql() && entry.getSqlAnalysis() != null && entry.getSqlAnalysis().getExecutionEstimate() != null) {
				total += entry.getSqlAnalysis().getExecutionEstimate().getEstimatedMs10m();
			}
		}
		return total;
	}

	public String getBatchEstimatedLabel() {
		int ms100k = getTotalEstimatedBatchMs100k();
		int ms10m = getTotalEstimatedBatchMs10m();
		if (ms100k == 0 && ms10m == 0) return "—";
		return "~" + formatMs(ms100k) + " @100K | ~" + formatMs(ms10m) + " @10M";
	}

	private static String formatMs(int ms) {
		if (ms < 1000) return ms + " ms";
		return String.format(java.util.Locale.US, "%.1f s", ms / 1000.0);
	}
}
