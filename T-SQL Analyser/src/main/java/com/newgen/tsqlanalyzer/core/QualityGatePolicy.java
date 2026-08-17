package com.newgen.tsqlanalyzer.core;

public class QualityGatePolicy {

	private final int maxCritical;
	private final int maxMajor;
	private final int maxComplexityScore;

	public QualityGatePolicy(int maxCritical, int maxMajor, int maxComplexityScore) {

		if (maxCritical < 0 || maxMajor < 0 || maxComplexityScore < 1) {
			throw new IllegalArgumentException("Quality-gate thresholds must be non-negative");
		}

		this.maxCritical = maxCritical;
		this.maxMajor = maxMajor;
		this.maxComplexityScore = maxComplexityScore;
	}

	public int getMaxCritical() {
		return maxCritical;
	}

	public int getMaxMajor() {
		return maxMajor;
	}

	public int getMaxComplexityScore() {
		return maxComplexityScore;
	}

	public static QualityGatePolicy defaults() {
		return new QualityGatePolicy(0, 5, 35);
	}
}