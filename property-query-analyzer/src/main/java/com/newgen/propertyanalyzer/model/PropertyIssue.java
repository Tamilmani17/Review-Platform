package com.newgen.propertyanalyzer.model;

import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.Severity;

public final class PropertyIssue {

	private final String propertyKey;
	private final int propertiesFileLine;
	private final int relativeSqlLine;
	private final int column;
	private final String ruleId;
	private final Severity severity;
	private final IssueType type;
	private final String title;
	private final String message;
	private final String recommendation;
	private final String snippet;

	public PropertyIssue(String propertyKey, int propertiesFileLine, int relativeSqlLine, int column, String ruleId,
			Severity severity, IssueType type, String title, String message, String recommendation, String snippet) {
		this.propertyKey = propertyKey;
		this.propertiesFileLine = propertiesFileLine;
		this.relativeSqlLine = relativeSqlLine;
		this.column = column;
		this.ruleId = ruleId;
		this.severity = severity;
		this.type = type;
		this.title = title;
		this.message = message;
		this.recommendation = recommendation;
		this.snippet = snippet;
	}

	public String getPropertyKey() {
		return propertyKey;
	}

	public int getPropertiesFileLine() {
		return propertiesFileLine;
	}

	public int getRelativeSqlLine() {
		return relativeSqlLine;
	}

	public int getColumn() {
		return column;
	}

	public String getRuleId() {
		return ruleId;
	}

	public Severity getSeverity() {
		return severity;
	}

	public IssueType getType() {
		return type;
	}

	public String getTitle() {
		return title;
	}

	public String getMessage() {
		return message;
	}

	public String getRecommendation() {
		return recommendation;
	}

	public String getSnippet() {
		return snippet;
	}
}
