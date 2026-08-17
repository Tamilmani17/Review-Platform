package com.newgen.tsqlanalyzer.core;

import java.util.ArrayList;
import java.util.List;

import com.newgen.tsqlanalyzer.model.ComplexityMetrics;
import com.newgen.tsqlanalyzer.model.QualityGateResult;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

public final class QualityGateEvaluator {

	public QualityGateResult evaluate(List<SqlIssue> issues, ComplexityMetrics metrics, QualityGatePolicy policy) {
		long critical = count(issues, Severity.CRITICAL);
		long major = count(issues, Severity.MAJOR);
		List<String> reasons = new ArrayList<>();

		if (critical > policy.getMaxCritical()) {
			reasons.add("Critical issues " + critical + " exceed allowed " + policy.getMaxCritical());
		}
		if (major > policy.getMaxMajor()) {
			reasons.add("Major issues " + major + " exceed allowed " + policy.getMaxMajor());
		}
		if (metrics != null && metrics.getComplexityScore() > policy.getMaxComplexityScore()) {
			reasons.add("Complexity score " + metrics.getComplexityScore() + " exceeds allowed "
					+ policy.getMaxComplexityScore());
		}
		return new QualityGateResult(reasons.isEmpty(), reasons);
	}

	private long count(List<SqlIssue> issues, Severity severity) {
		return issues.stream().filter(issue -> issue.getSeverity() == severity).count();
	}
}
