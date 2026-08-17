package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.core.SqlToken;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

public final class TsqlLexicalSyntaxRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-001",
			"Lexical / Delimiter Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Detects unclosed string literals, unclosed block comments, unclosed bracket identifiers, and mismatched parentheses."
	);

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		String originalSql = context.getOriginalSql();

		// 1. Scan for unclosed strings, comments, and bracket identifiers
		inspectDelimiters(context, originalSql, issues);

		// 2. Scan for unbalanced parentheses and brackets in token stream
		inspectMismatchedParentheses(context, issues);

		return issues;
	}

	private void inspectDelimiters(AnalysisContext context, String sql, List<SqlIssue> issues) {
		int index = 0;
		int len = sql.length();

		while (index < len) {
			char c = sql.charAt(index);

			if (c == '\'') {
				int strStart = index;
				index++;
				boolean closed = false;
				while (index < len) {
					if (sql.charAt(index) == '\'') {
						if (index + 1 < len && sql.charAt(index + 1) == '\'') {
							index += 2;
						} else {
							closed = true;
							index++;
							break;
						}
					} else {
						index++;
					}
				}
				if (!closed) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Unclosed string literal",
							"Unclosed string literal detected. A closing single quote (') was not found before the end of the script.",
							"Close the string literal with a matching single quote (').",
							context.lineOf(strStart),
							context.columnOf(strStart),
							context.snippetAt(strStart)
					));
					return;
				}
				continue;
			}

			if (c == '-' && index + 1 < len && sql.charAt(index + 1) == '-') {
				index += 2;
				while (index < len && sql.charAt(index) != '\n') {
					index++;
				}
				continue;
			}

			if (c == '/' && index + 1 < len && sql.charAt(index + 1) == '*') {
				int commentStart = index;
				index += 2;
				int depth = 1;
				boolean closed = false;
				while (index < len) {
					if (sql.charAt(index) == '/' && index + 1 < len && sql.charAt(index + 1) == '*') {
						depth++;
						index += 2;
					} else if (sql.charAt(index) == '*' && index + 1 < len && sql.charAt(index + 1) == '/') {
						depth--;
						index += 2;
						if (depth == 0) {
							closed = true;
							break;
						}
					} else {
						index++;
					}
				}
				if (!closed) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Unclosed block comment",
							"Unclosed block comment (/*) detected. A matching closing comment tag (*/) was not found.",
							"Close the block comment with */.",
							context.lineOf(commentStart),
							context.columnOf(commentStart),
							context.snippetAt(commentStart)
					));
					return;
				}
				continue;
			}

			if (c == '[') {
				int bracketStart = index;
				index++;
				boolean closed = false;
				while (index < len && sql.charAt(index) != '\n') {
					if (sql.charAt(index) == ']') {
						if (index + 1 < len && sql.charAt(index + 1) == ']') {
							index += 2;
						} else {
							closed = true;
							index++;
							break;
						}
					} else {
						index++;
					}
				}
				if (!closed) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Unclosed bracket identifier",
							"Unclosed bracket identifier ([) detected. A closing bracket (]) was not found on the same line.",
							"Close the identifier with a matching square bracket (]).",
							context.lineOf(bracketStart),
							context.columnOf(bracketStart),
							context.snippetAt(bracketStart)
					));
					return;
				}
				continue;
			}

			index++;
		}
	}

	private void inspectMismatchedParentheses(AnalysisContext context, List<SqlIssue> issues) {
		List<SqlToken> tokens = context.getTokens();
		Stack<SqlToken> parenStack = new Stack<SqlToken>();

		for (SqlToken token : tokens) {
			String text = token.getText();
			if ("(".equals(text)) {
				parenStack.push(token);
			} else if (")".equals(text)) {
				if (parenStack.isEmpty()) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Unexpected closing parenthesis",
							"Unexpected closing parenthesis ')' without a matching opening parenthesis.",
							"Remove the extra closing parenthesis or check the statement structure.",
							token.getLine(),
							token.getColumn(),
							context.snippetForLine(token.getLine())
					));
				} else {
					parenStack.pop();
				}
			}
		}

		while (!parenStack.isEmpty()) {
			SqlToken unclosed = parenStack.pop();
			issues.add(new SqlIssue(
					DESCRIPTOR.getId(),
					DESCRIPTOR.getDefaultSeverity(),
					DESCRIPTOR.getType(),
					"Unclosed parenthesis",
					"Unclosed opening parenthesis '(' without a matching closing parenthesis.",
					"Add a matching closing parenthesis ')' where appropriate.",
					unclosed.getLine(),
					unclosed.getColumn(),
					context.snippetForLine(unclosed.getLine())
			));
		}
	}
}
