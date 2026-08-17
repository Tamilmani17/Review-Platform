package com.newgen.propertyanalyzer.template;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RuleCheck {

	public enum Status {
		PASSED, FAILED, WARNING
	}

	private final int ruleNumber;
	private final String ruleName;
	private final Status status;
	private final String message;
	private final List<String> details;

	public RuleCheck(int ruleNumber, String ruleName, Status status, String message, List<String> details) {
		this.ruleNumber = ruleNumber;
		this.ruleName = ruleName;
		this.status = status;
		this.message = message;
		this.details = details == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<String>(details));
	}

	public int getRuleNumber() {
		return ruleNumber;
	}

	public String getRuleName() {
		return ruleName;
	}

	public Status getStatus() {
		return status;
	}

	public String getMessage() {
		return message;
	}

	public List<String> getDetails() {
		return details;
	}
}
