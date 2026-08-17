package com.newgen.tsqlanalyzer.model;

public enum Severity {
	CRITICAL(4), MAJOR(3), MINOR(2), INFO(1);

	private final int rank;

	Severity(int rank) {
		this.rank = rank;
	}

	public int getRank() {
		return rank;
	}
}
