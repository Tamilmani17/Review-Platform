package com.newgen.tsqlanalyzer.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AnalysisResult {

	private final String fileName;
	private final SqlObjectType objectType;
	private final List<BatchAnalysis> batches;
	private final Instant analyzedAt;
	private final long analysisDurationMillis;
	private final AnalysisSummary summary;
	private final ComplexityMetrics metrics;
	private final QualityGateResult qualityGate;
	private final ExecutionEstimate executionEstimate;
	private final List<SqlIssue> issues;

	public AnalysisResult(String fileName, Instant analyzedAt, long analysisDurationMillis, AnalysisSummary summary,
			ComplexityMetrics metrics, QualityGateResult qualityGate, List<SqlIssue> issues) {
		this(fileName, SqlObjectType.SCRIPT, Collections.<BatchAnalysis>emptyList(), analyzedAt, analysisDurationMillis,
				summary, metrics, qualityGate, null, issues);
	}

	public AnalysisResult(String fileName, SqlObjectType objectType, List<BatchAnalysis> batches, Instant analyzedAt,
			long analysisDurationMillis, AnalysisSummary summary, ComplexityMetrics metrics,
			QualityGateResult qualityGate, List<SqlIssue> issues) {
		this(fileName, objectType, batches, analyzedAt, analysisDurationMillis, summary, metrics, qualityGate, null,
				issues);
	}

	public AnalysisResult(String fileName, SqlObjectType objectType, List<BatchAnalysis> batches, Instant analyzedAt,
			long analysisDurationMillis, AnalysisSummary summary, ComplexityMetrics metrics,
			QualityGateResult qualityGate, ExecutionEstimate executionEstimate, List<SqlIssue> issues) {

		this.fileName = fileName;
		this.objectType = objectType;
		this.batches = Collections.unmodifiableList(new ArrayList<BatchAnalysis>(batches));
		this.analyzedAt = analyzedAt;
		this.analysisDurationMillis = analysisDurationMillis;
		this.summary = summary;
		this.metrics = metrics;
		this.qualityGate = qualityGate;
		this.executionEstimate = executionEstimate;

		this.issues = Collections.unmodifiableList(new ArrayList<SqlIssue>(issues));
	}

	public String getFileName() {
		return fileName;
	}

	public SqlObjectType getObjectType() { return objectType; }

	public List<BatchAnalysis> getBatches() { return batches; }

	public Instant getAnalyzedAt() {
		return analyzedAt;
	}

	public long getAnalysisDurationMillis() {
		return analysisDurationMillis;
	}

	public AnalysisSummary getSummary() {
		return summary;
	}

	public ComplexityMetrics getMetrics() {
		return metrics;
	}

	public QualityGateResult getQualityGate() {
		return qualityGate;
	}

	public ExecutionEstimate getExecutionEstimate() {
		return executionEstimate;
	}

	public List<SqlIssue> getIssues() {
		return issues;
	}
}
