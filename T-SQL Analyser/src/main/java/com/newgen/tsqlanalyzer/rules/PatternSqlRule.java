package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.SqlIssue;

final class PatternSqlRule implements SqlRule {

	enum Source {
		CODE_ONLY, COMMENTS_REMOVED
	}

	private static final int MAX_FINDINGS_PER_RULE = 100;

	private final RuleDescriptor descriptor;
	private final Pattern pattern;
	private final Source source;
	private final int anchorGroup;
	private final String message;
	private final String recommendation;

	PatternSqlRule(RuleDescriptor descriptor, Pattern pattern, Source source, int anchorGroup, String message,
			String recommendation) {
		this.descriptor = descriptor;
		this.pattern = pattern;
		this.source = source;
		this.anchorGroup = anchorGroup;
		this.message = message;
		this.recommendation = recommendation;
	}

	@Override
	public RuleDescriptor descriptor() {
		return descriptor;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		String sql = source == Source.CODE_ONLY ? context.getCodeOnly() : context.getCommentsRemoved();
		Matcher matcher = pattern.matcher(sql);
		List<SqlIssue> issues = new ArrayList<>();
		Set<Integer> reportedOffsets = new HashSet<>();

		while (matcher.find() && issues.size() < MAX_FINDINGS_PER_RULE) {
			int offset = matcher.start(anchorGroup);
			if (reportedOffsets.add(offset)) {
				issues.add(issueAt(context, offset));
			}
		}
		return issues;
	}

	private SqlIssue issueAt(AnalysisContext context, int offset) {
		return new SqlIssue(descriptor.getId(), descriptor.getDefaultSeverity(), descriptor.getType(),
				descriptor.getTitle(), message, recommendation, context.lineOf(offset), context.columnOf(offset),
				context.snippetAt(offset));
	}
}
