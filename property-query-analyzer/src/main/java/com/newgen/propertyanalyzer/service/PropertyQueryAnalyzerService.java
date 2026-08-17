package com.newgen.propertyanalyzer.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.newgen.propertyanalyzer.detector.DetectionResult;
import com.newgen.propertyanalyzer.detector.SqlPropertyDetector;
import com.newgen.propertyanalyzer.model.PropertyAnalysisResult;
import com.newgen.propertyanalyzer.model.PropertyEntry;
import com.newgen.propertyanalyzer.model.PropertyEntryAnalysis;
import com.newgen.propertyanalyzer.model.PropertyIssue;
import com.newgen.propertyanalyzer.parser.PropertyFileParser;
import com.newgen.tsqlanalyzer.core.QualityGateEvaluator;
import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.model.AnalysisResult;
import com.newgen.tsqlanalyzer.model.AnalysisSummary;
import com.newgen.tsqlanalyzer.model.QualityGateResult;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

@Service
public class PropertyQueryAnalyzerService {

	private final SqlAnalyzerEngine sqlEngine;
	private final PropertyFileParser parser;
	private final SqlPropertyDetector detector;
	private final QualityGateEvaluator qualityGateEvaluator;
	private final QualityGatePolicy qualityGatePolicy;
	private final com.newgen.propertyanalyzer.template.TemplateConfigValidator templateValidator;
	private final Clock clock;

	@org.springframework.beans.factory.annotation.Autowired
	public PropertyQueryAnalyzerService(SqlAnalyzerEngine sqlEngine) {
		this(sqlEngine, new PropertyFileParser(), new SqlPropertyDetector(), new QualityGateEvaluator(),
				QualityGatePolicy.defaults(), new com.newgen.propertyanalyzer.template.TemplateConfigValidator(), Clock.systemUTC());
	}

	public PropertyQueryAnalyzerService(SqlAnalyzerEngine sqlEngine, PropertyFileParser parser,
			SqlPropertyDetector detector, QualityGateEvaluator qualityGateEvaluator,
			QualityGatePolicy qualityGatePolicy, com.newgen.propertyanalyzer.template.TemplateConfigValidator templateValidator, Clock clock) {
		this.sqlEngine = sqlEngine;
		this.parser = parser;
		this.detector = detector;
		this.qualityGateEvaluator = qualityGateEvaluator;
		this.qualityGatePolicy = qualityGatePolicy;
		this.templateValidator = templateValidator == null ? new com.newgen.propertyanalyzer.template.TemplateConfigValidator() : templateValidator;
		this.clock = clock;
	}

	public PropertyAnalysisResult analyze(String fileName, String content) {
		return analyze(fileName, content, null, null);
	}

	public PropertyAnalysisResult analyze(String fileName, String content, String htmlFileName, String htmlContent) {
		if (content == null || content.trim().isEmpty()) {
			throw new IllegalArgumentException("Properties content must not be blank");
		}

		long started = System.nanoTime();
		String safeName = (fileName == null || fileName.trim().isEmpty()) ? "application.properties" : fileName.trim();

		List<PropertyEntry> parsedEntries = parser.parse(content);
		List<PropertyEntryAnalysis> entryAnalyses = new ArrayList<PropertyEntryAnalysis>();
		List<PropertyIssue> allIssues = new ArrayList<PropertyIssue>();
		List<SqlIssue> rawIssuesForGate = new ArrayList<SqlIssue>();

		int sqlCount = 0;
		int nonSqlCount = 0;
		int sqlWithIssuesCount = 0;
		int cleanSqlCount = 0;

		for (PropertyEntry entry : parsedEntries) {
			DetectionResult detection = detector.detect(entry);

			if (detection.isSql()) {
				sqlCount++;
				String virtualSqlFileName = safeName + "[" + entry.getKey() + "]";
				AnalysisResult sqlResult = sqlEngine.analyze(virtualSqlFileName, entry.getUnescapedValue());

				List<PropertyIssue> entryIssues = new ArrayList<PropertyIssue>();
				for (SqlIssue issue : sqlResult.getIssues()) {
					int lineOffset = issue.getLine() - 1;
					int propertiesLine = Math.min(entry.getStartLine() + lineOffset, entry.getEndLine());

					PropertyIssue propIssue = new PropertyIssue(
							entry.getKey(),
							propertiesLine,
							issue.getLine(),
							issue.getColumn(),
							issue.getRuleId(),
							issue.getSeverity(),
							issue.getType(),
							issue.getTitle(),
							issue.getMessage(),
							issue.getRecommendation(),
							issue.getSnippet()
					);
					entryIssues.add(propIssue);
					allIssues.add(propIssue);
					rawIssuesForGate.add(issue);
				}

				boolean passedGate = sqlResult.getQualityGate().isPassed();
				if (entryIssues.isEmpty()) {
					cleanSqlCount++;
				} else {
					sqlWithIssuesCount++;
				}

				entryAnalyses.add(new PropertyEntryAnalysis(
						entry.getSection(),
						entry.getKey(),
						entry.getStartLine(),
						entry.getEndLine(),
						true,
						detection.getConfidence(),
						detection.getReason(),
						entry.getRawValue(),
						entry.getUnescapedValue(),
						sqlResult,
						entryIssues,
						passedGate
				));
			} else {
				nonSqlCount++;
			}
		}

		Map<Severity, Long> severityCounts = new EnumMap<Severity, Long>(Severity.class);
		for (Severity severity : Severity.values()) {
			long count = 0;
			for (PropertyIssue issue : allIssues) {
				if (issue.getSeverity() == severity) {
					count++;
				}
			}
			severityCounts.put(severity, count);
		}

		QualityGateResult overallGate = qualityGateEvaluator.evaluate(rawIssuesForGate, null, qualityGatePolicy);
		com.newgen.propertyanalyzer.template.TemplateValidationResult templateValidation = templateValidator.validate(content, htmlFileName, htmlContent);

		long durationMillis = Math.max(0, (System.nanoTime() - started) / 1_000_000);

		return new PropertyAnalysisResult(
				safeName,
				parsedEntries.size(),
				sqlCount,
				nonSqlCount,
				sqlWithIssuesCount,
				cleanSqlCount,
				Instant.now(clock),
				durationMillis,
				new AnalysisSummary(allIssues.size(), severityCounts),
				overallGate,
				templateValidation,
				entryAnalyses
		);
	}
}
