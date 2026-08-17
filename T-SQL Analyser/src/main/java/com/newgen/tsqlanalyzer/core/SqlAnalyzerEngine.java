package com.newgen.tsqlanalyzer.core;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.newgen.tsqlanalyzer.model.AnalysisResult;
import com.newgen.tsqlanalyzer.model.AnalysisSummary;

import com.newgen.tsqlanalyzer.model.BatchAnalysis;
import com.newgen.tsqlanalyzer.model.ComplexityMetrics;
import com.newgen.tsqlanalyzer.model.ExecutionEstimate;
import com.newgen.tsqlanalyzer.model.QualityGateResult;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;
import com.newgen.tsqlanalyzer.model.SqlObjectType;
import com.newgen.tsqlanalyzer.rules.SqlRule;
import com.newgen.tsqlanalyzer.rules.StandardRuleCatalog;

public final class SqlAnalyzerEngine {

	private final List<SqlRule> rules;
	private final QualityGatePolicy qualityGatePolicy;
	private final ComplexityCalculator complexityCalculator;
	private final QualityGateEvaluator qualityGateEvaluator;
	private final Clock clock;
	private final GoBatchSplitter batchSplitter;
	private final SqlObjectClassifier objectClassifier;
	private final QueryCostEstimator costEstimator;

	public SqlAnalyzerEngine(QualityGatePolicy qualityGatePolicy) {
		this(StandardRuleCatalog.createRules(), qualityGatePolicy, Clock.systemUTC());
	}

	SqlAnalyzerEngine(List<SqlRule> rules, QualityGatePolicy qualityGatePolicy, Clock clock) {
		this.rules = Collections.unmodifiableList(new ArrayList<SqlRule>(rules));
		this.qualityGatePolicy = qualityGatePolicy;
		this.complexityCalculator = new ComplexityCalculator();
		this.qualityGateEvaluator = new QualityGateEvaluator();
		this.clock = clock;
		this.batchSplitter = new GoBatchSplitter();
		this.objectClassifier = new SqlObjectClassifier();
		this.costEstimator = new QueryCostEstimator();
	}

	public AnalysisResult analyze(String fileName, String sql) {
		if (sql == null || sql.isEmpty()) {
			throw new IllegalArgumentException("SQL text must not be blank");
		}
		String safeName = fileName == null || fileName.isEmpty() ? "inline.sql" : fileName;
		long started = System.nanoTime();
		List<SqlIssue> issues = new ArrayList<>();
		List<BatchAnalysis> batchAnalyses = new ArrayList<BatchAnalysis>();
		List<SqlObjectType> objectTypes = new ArrayList<SqlObjectType>();
		for (SqlBatch batch : batchSplitter.split(sql)) {
			AnalysisContext batchContext = new AnalysisContext(batch.getSql());
			SqlObjectType type = objectClassifier.classify(batch.getSql());
			objectTypes.add(type);
			batchAnalyses.add(new BatchAnalysis(batch.getNumber(), batch.getStartLine(), batch.getEndLine(), type));
			for (SqlRule rule : rules) {
				for (SqlIssue issue : rule.inspect(batchContext)) {
					issues.add(translateIssue(issue, batch.getStartLine() - 1));
				}
			}
		}
		issues.sort(Comparator.comparingInt(SqlIssue::getLine)
				.thenComparing(Comparator.comparingInt((SqlIssue issue) -> issue.getSeverity().getRank()).reversed())
				.thenComparing(SqlIssue::getRuleId));

		AnalysisContext fullContext = new AnalysisContext(sql);
		ComplexityMetrics metrics = complexityCalculator.calculate(fullContext);
		QualityGateResult qualityGate = qualityGateEvaluator.evaluate(issues, metrics, qualityGatePolicy);
		ExecutionEstimate executionEstimate = costEstimator.estimate(fullContext, issues);
		Map<Severity, Long> severityCounts = new EnumMap<>(Severity.class);
		for (Severity severity : Severity.values()) {
			severityCounts.put(severity, issues.stream().filter(issue -> issue.getSeverity() == severity).count());
		}
		long durationMillis = Math.max(0, (System.nanoTime() - started) / 1_000_000);

		return new AnalysisResult(safeName, overallType(objectTypes), batchAnalyses, Instant.now(clock), durationMillis,
				new AnalysisSummary(issues.size(), severityCounts), metrics, qualityGate, executionEstimate, issues);
	}

	private SqlIssue translateIssue(SqlIssue issue, int lineOffset) {
		return new SqlIssue(issue.getRuleId(), issue.getSeverity(), issue.getType(), issue.getTitle(), issue.getMessage(),
				issue.getRecommendation(), issue.getLine() + lineOffset, issue.getColumn(), issue.getSnippet());
	}

	private SqlObjectType overallType(List<SqlObjectType> types) {
		if (types.isEmpty()) return SqlObjectType.SCRIPT;
		SqlObjectType first = types.get(0);
		for (SqlObjectType type : types) if (type != first) return SqlObjectType.MIXED;
		return first;
	}

	public List<RuleDescriptor> rules() {
		return rules.stream().flatMap(r -> r.descriptors().stream()).distinct().collect(Collectors.toList());
	}
}
