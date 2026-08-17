package com.newgen.tsqlanalyzer.model;

/** Metadata for one SQL Server batch separated by a standalone GO command. */
public final class BatchAnalysis {

	private final int number;
	private final int startLine;
	private final int endLine;
	private final SqlObjectType objectType;

	public BatchAnalysis(int number, int startLine, int endLine, SqlObjectType objectType) {
		this.number = number;
		this.startLine = startLine;
		this.endLine = endLine;
		this.objectType = objectType;
	}

	public int getNumber() { return number; }
	public int getStartLine() { return startLine; }
	public int getEndLine() { return endLine; }
	public SqlObjectType getObjectType() { return objectType; }
}
