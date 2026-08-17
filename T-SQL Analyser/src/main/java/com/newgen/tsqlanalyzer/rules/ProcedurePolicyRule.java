package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.SqlIssue;

final class ProcedurePolicyRule implements SqlRule {

	enum Policy {
		NOCOUNT, TRANSACTION_TRY_CATCH, XACT_ABORT
	}

	private static final Pattern PROCEDURE = Pattern
			.compile("(?i)\\b(?:CREATE(?:\\s+OR\\s+ALTER)?|ALTER)\\s+PROC(?:EDURE)?\\b");
	private static final Pattern TRANSACTION = Pattern
			.compile("(?i)\\bBEGIN\\s+(?:DISTRIBUTED\\s+)?TRAN(?:SACTION)?\\b");
	private static final Pattern NOCOUNT = Pattern.compile("(?i)\\bSET\\s+NOCOUNT\\s+ON\\b");
	private static final Pattern TRY = Pattern.compile("(?i)\\bBEGIN\\s+TRY\\b");
	private static final Pattern CATCH = Pattern.compile("(?i)\\bBEGIN\\s+CATCH\\b");
	private static final Pattern XACT_ABORT = Pattern.compile("(?i)\\bSET\\s+XACT_ABORT\\s+ON\\b");

	private final Policy policy;
	private final RuleDescriptor descriptor;
	private final String message;
	private final String recommendation;

	ProcedurePolicyRule(Policy policy, RuleDescriptor descriptor, String message, String recommendation) {
		this.policy = policy;
		this.descriptor = descriptor;
		this.message = message;
		this.recommendation = recommendation;
	}

	@Override
	public RuleDescriptor descriptor() {
		return descriptor;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		String sql = context.getCodeOnly();
		Matcher anchor;
		boolean violated;

		if (policy == Policy.NOCOUNT) {
			anchor = PROCEDURE.matcher(sql);
			violated = anchor.find() && !NOCOUNT.matcher(sql).find();
		} else {
			anchor = TRANSACTION.matcher(sql);
			boolean hasTransaction = anchor.find();
			switch (policy) {

			case TRANSACTION_TRY_CATCH:
				violated = hasTransaction && !(TRY.matcher(sql).find() && CATCH.matcher(sql).find());
				break;

			case XACT_ABORT:
				violated = hasTransaction && !XACT_ABORT.matcher(sql).find();
				break;

			default:
				violated = false;
				break;
			}
		}

		if (!violated) {
			return new ArrayList<SqlIssue>();
		}
		int offset = anchor.start();
		List<SqlIssue> issues = new ArrayList<>(1);
		issues.add(new SqlIssue(descriptor.getId(), descriptor.getDefaultSeverity(), descriptor.getType(),
				descriptor.getTitle(), message, recommendation, context.lineOf(offset), context.columnOf(offset),
				context.snippetAt(offset)));
		return issues;
	}
}
