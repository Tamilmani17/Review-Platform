package com.newgen.tsqlanalyzer.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ExecutionEstimate {

	public enum LatencyTier {
		FAST, MODERATE, SLOW, CRITICAL_RISK
	}

	private final LatencyTier latencyTier;
	private final String summaryLabel;
	private final int estimatedMs10k;
	private final int estimatedMs100k;
	private final int estimatedMs1m;
	private final int estimatedMs10m;
	private final String complexityClass;
	private final List<String> bottlenecks;
	private final String optimizationPotential;
	private final int optimizedMs10m;

	public ExecutionEstimate(LatencyTier latencyTier, String summaryLabel, int estimatedMs10k, int estimatedMs100k,
			int estimatedMs1m, int estimatedMs10m, String complexityClass, List<String> bottlenecks,
			String optimizationPotential, int optimizedMs10m) {
		this.latencyTier = latencyTier;
		this.summaryLabel = summaryLabel == null ? "" : summaryLabel;
		this.estimatedMs10k = Math.max(1, estimatedMs10k);
		this.estimatedMs100k = Math.max(1, estimatedMs100k);
		this.estimatedMs1m = Math.max(1, estimatedMs1m);
		this.estimatedMs10m = Math.max(1, estimatedMs10m);
		this.complexityClass = complexityClass == null ? "O(log N)" : complexityClass;
		this.bottlenecks = bottlenecks == null ? Collections.<String>emptyList()
				: Collections.unmodifiableList(new ArrayList<String>(bottlenecks));
		this.optimizationPotential = optimizationPotential == null ? "" : optimizationPotential;
		this.optimizedMs10m = Math.max(1, optimizedMs10m);
	}

	public LatencyTier getLatencyTier() {
		return latencyTier;
	}

	public String getSummaryLabel() {
		return summaryLabel;
	}

	public int getEstimatedMs10k() {
		return estimatedMs10k;
	}

	public int getEstimatedMs100k() {
		return estimatedMs100k;
	}

	public int getEstimatedMs1m() {
		return estimatedMs1m;
	}

	public int getEstimatedMs10m() {
		return estimatedMs10m;
	}

	public String getComplexityClass() {
		return complexityClass;
	}

	public List<String> getBottlenecks() {
		return bottlenecks;
	}

	public String getOptimizationPotential() {
		return optimizationPotential;
	}

	public int getOptimizedMs10m() {
		return optimizedMs10m;
	}
}
