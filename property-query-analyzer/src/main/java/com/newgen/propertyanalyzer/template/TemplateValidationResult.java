package com.newgen.propertyanalyzer.template;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class TemplateValidationResult {

	private final boolean templateConfig;
	private final boolean allRulesSatisfied;
	private final List<RuleCheck> rules;
	private final List<ColumnMappingCheck> columnMappings;
	private final int totalMappingsCount;
	private final int matchedMappingsCount;
	private final int failedMappingsCount;
	private final HtmlCrossCheckResult htmlCrossCheck;

	public TemplateValidationResult(boolean templateConfig, boolean allRulesSatisfied, List<RuleCheck> rules,
			List<ColumnMappingCheck> columnMappings, int totalMappingsCount, int matchedMappingsCount,
			int failedMappingsCount) {
		this(templateConfig, allRulesSatisfied, rules, columnMappings, totalMappingsCount, matchedMappingsCount,
				failedMappingsCount, HtmlCrossCheckResult.notProvided());
	}

	public TemplateValidationResult(boolean templateConfig, boolean allRulesSatisfied, List<RuleCheck> rules,
			List<ColumnMappingCheck> columnMappings, int totalMappingsCount, int matchedMappingsCount,
			int failedMappingsCount, HtmlCrossCheckResult htmlCrossCheck) {
		this.templateConfig = templateConfig;
		this.allRulesSatisfied = allRulesSatisfied;
		this.rules = rules == null ? Collections.<RuleCheck>emptyList()
				: Collections.unmodifiableList(new ArrayList<RuleCheck>(rules));
		this.columnMappings = columnMappings == null ? Collections.<ColumnMappingCheck>emptyList()
				: Collections.unmodifiableList(new ArrayList<ColumnMappingCheck>(columnMappings));
		this.totalMappingsCount = totalMappingsCount;
		this.matchedMappingsCount = matchedMappingsCount;
		this.failedMappingsCount = failedMappingsCount;
		this.htmlCrossCheck = htmlCrossCheck == null ? HtmlCrossCheckResult.notProvided() : htmlCrossCheck;
	}

	public static TemplateValidationResult notTemplate() {
		return new TemplateValidationResult(false, true, Collections.<RuleCheck>emptyList(),
				Collections.<ColumnMappingCheck>emptyList(), 0, 0, 0, HtmlCrossCheckResult.notProvided());
	}

	public boolean isTemplateConfig() {
		return templateConfig;
	}

	public boolean isAllRulesSatisfied() {
		return allRulesSatisfied;
	}

	public List<RuleCheck> getRules() {
		return rules;
	}

	public List<ColumnMappingCheck> getColumnMappings() {
		return columnMappings;
	}

	public int getTotalMappingsCount() {
		return totalMappingsCount;
	}

	public int getMatchedMappingsCount() {
		return matchedMappingsCount;
	}

	public int getFailedMappingsCount() {
		return failedMappingsCount;
	}

	public HtmlCrossCheckResult getHtmlCrossCheck() {
		return htmlCrossCheck;
	}
}
