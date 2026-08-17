package com.newgen.tsqlanalyzer.core;

final class SqlBatch {

	private final int number;
	private final int startLine;
	private final int endLine;
	private final String sql;

	SqlBatch(int number, int startLine, int endLine, String sql) {
		this.number = number;
		this.startLine = startLine;
		this.endLine = endLine;
		this.sql = sql;
	}

	int getNumber() { return number; }
	int getStartLine() { return startLine; }
	int getEndLine() { return endLine; }
	String getSql() { return sql; }
}
