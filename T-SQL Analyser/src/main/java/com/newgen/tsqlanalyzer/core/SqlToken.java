package com.newgen.tsqlanalyzer.core;

public final class SqlToken {

	private final String text;
	private final int offset;
	private final int line;
	private final int column;
	private final TokenKind kind;

	public SqlToken(String text, int offset, int line, int column, TokenKind kind) {

		this.text = text;
		this.offset = offset;
		this.line = line;
		this.column = column;
		this.kind = kind;
	}

	public String getText() {
		return text;
	}

	public int getOffset() {
		return offset;
	}

	public int getLine() {
		return line;
	}

	public int getColumn() {
		return column;
	}

	public TokenKind getKind() {
		return kind;
	}

	public enum TokenKind {
		WORD, NUMBER, VARIABLE, SYMBOL
	}

	public String upper() {
		return text.toUpperCase();
	}
}