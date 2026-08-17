package com.newgen.tsqlanalyzer.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class QualityGateResult {

	private final boolean passed;
	private final List<String> reasons;

	public QualityGateResult(boolean passed, List<String> reasons) {

		this.passed = passed;

		this.reasons = Collections.unmodifiableList(new ArrayList<String>(reasons));
	}

	public boolean isPassed() {
		return passed;
	}

	public List<String> getReasons() {
		return reasons;
	}
}