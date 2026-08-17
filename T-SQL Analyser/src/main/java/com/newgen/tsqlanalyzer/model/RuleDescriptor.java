package com.newgen.tsqlanalyzer.model;

public class RuleDescriptor {

	private final String id;
	private final String title;
	private final Severity defaultSeverity;
	private final IssueType type;
	private final String description;

	public RuleDescriptor(String id, String title, Severity defaultSeverity, IssueType type, String description) {

		this.id = id;
		this.title = title;
		this.defaultSeverity = defaultSeverity;
		this.type = type;
		this.description = description;
	}

	public String getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public Severity getDefaultSeverity() {
		return defaultSeverity;
	}

	public IssueType getType() {
		return type;
	}

	public String getDescription() {
		return description;
	}
}