package com.newgen.tsqlanalyzer.model;

public class ComplexityMetrics {

	private final int linesOfCode;
	private final int statementCount;
	private final int cyclomaticComplexity;
	private final int maximumNestingDepth;
	private final int loopCount;
	private final int dynamicSqlCount;
	private final int complexityScore;
	private final String risk;

	public ComplexityMetrics(int linesOfCode, int statementCount, int cyclomaticComplexity, int maximumNestingDepth,
			int loopCount, int dynamicSqlCount, int complexityScore, String risk) {

		this.linesOfCode = linesOfCode;
		this.statementCount = statementCount;
		this.cyclomaticComplexity = cyclomaticComplexity;
		this.maximumNestingDepth = maximumNestingDepth;
		this.loopCount = loopCount;
		this.dynamicSqlCount = dynamicSqlCount;
		this.complexityScore = complexityScore;
		this.risk = risk;
	}

	public int getLinesOfCode() {
		return linesOfCode;
	}

	public int getStatementCount() {
		return statementCount;
	}

	public int getCyclomaticComplexity() {
		return cyclomaticComplexity;
	}

	public int getMaximumNestingDepth() {
		return maximumNestingDepth;
	}

	public int getLoopCount() {
		return loopCount;
	}

	public int getDynamicSqlCount() {
		return dynamicSqlCount;
	}

	public int getComplexityScore() {
		return complexityScore;
	}

	public String getRisk() {
		return risk;
	}
}