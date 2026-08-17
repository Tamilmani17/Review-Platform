package com.newgen.tsqlanalyzer.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class AnalysisSummary {

	private final int totalIssues;
	private final Map<Severity, Long> issuesBySeverity;

	public AnalysisSummary(int totalIssues, Map<Severity, Long> issuesBySeverity) {

		this.totalIssues = totalIssues;

		this.issuesBySeverity = Collections.unmodifiableMap(new HashMap<Severity, Long>(issuesBySeverity));
	}

	public int getTotalIssues() {
		return totalIssues;
	}

	public Map<Severity, Long> getIssuesBySeverity() {
		return issuesBySeverity;
	}
}