package com.newgen.tsqlanalyzer.model;

public class SqlIssue {

	private final String ruleId;
	private final Severity severity;
	private final IssueType type;
	private final String title;
	private final String message;
	private final String recommendation;
	private final int line;
	private final int column;
	private final String snippet;

	public SqlIssue(String ruleId, Severity severity, IssueType type, String title, String message,
			String recommendation, int line, int column, String snippet) {

		this.ruleId = ruleId;
		this.severity = severity;
		this.type = type;
		this.title = title;
		this.message = message;
		this.recommendation = recommendation;
		this.line = line;
		this.column = column;
		this.snippet = snippet;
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

	public int getLine() {
		return line;
	}

	public int getColumn() {
		return column;
	}

	public String getSnippet() {
		return snippet;
	}
}