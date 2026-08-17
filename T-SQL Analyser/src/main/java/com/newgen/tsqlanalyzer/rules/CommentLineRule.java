package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

final class FullLineCommentRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor("TSA-MAINT-003",
			"Comment lines should be removed", Severity.MINOR, IssueType.CODE_SMELL,
			"Full-line comments add noise and should be removed or replaced with documentation.");

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {

		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		Set<Integer> reportedLines = new HashSet<Integer>();
		String sql = context.getOriginalSql();
		boolean[] commentChars = CommentLineSupport.commentCharacterMask(sql);
		int[] lineStarts = CommentLineSupport.lineStarts(sql);
		String[] lines = sql.split("\\n", -1);

		for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {

			String line = lines[lineIndex];

			if (!CommentLineSupport.isFullCommentLine(line, commentChars, lineStarts[lineIndex])) {
				continue;
			}

			int oneBasedLine = lineIndex + 1;

			if (reportedLines.add(oneBasedLine)) {
				issues.add(new SqlIssue(DESCRIPTOR.getId(), DESCRIPTOR.getDefaultSeverity(), DESCRIPTOR.getType(),
						DESCRIPTOR.getTitle(), "A full-line comment was detected.", "Remove obsolete comment lines.",
						oneBasedLine, CommentLineSupport.firstNonWhitespaceColumn(line),
						context.snippetForLine(oneBasedLine)));
			}
		}

		return issues;
	}
}

final class CommentedOutSqlRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor("TSA-MAINT-004", "Commented-out SQL detected",
			Severity.MINOR, IssueType.CODE_SMELL,
			"Commented-out SQL often indicates dead code or incomplete cleanup.");

	private static final Pattern COMMENTED_SQL = Pattern.compile(
			"^\\s*--\\s*(SELECT|INSERT|UPDATE|DELETE|MERGE|CREATE|ALTER|DROP|EXEC(?:UTE)?|WITH|DECLARE|SET|BEGIN|COMMIT|ROLLBACK|TRUNCATE)\\b",
			Pattern.CASE_INSENSITIVE);

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {

		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		Set<Integer> reportedLines = new HashSet<Integer>();
		String[] lines = context.getOriginalSql().split("\\n", -1);

		for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {

			String line = lines[lineIndex];
			Matcher matcher = COMMENTED_SQL.matcher(line);

			if (!matcher.find()) {
				continue;
			}

			int oneBasedLine = lineIndex + 1;

			if (reportedLines.add(oneBasedLine)) {
				issues.add(new SqlIssue(DESCRIPTOR.getId(), DESCRIPTOR.getDefaultSeverity(), DESCRIPTOR.getType(),
						DESCRIPTOR.getTitle(), "Commented-out SQL was detected on this line.",
						"Remove dead SQL or restore it intentionally with tests.", oneBasedLine,
						CommentLineSupport.firstNonWhitespaceColumn(line), context.snippetForLine(oneBasedLine)));
			}
		}

		return issues;
	}
}

final class CommentLineSupport {

	private CommentLineSupport() {
	}

	static boolean[] commentCharacterMask(String sql) {

		boolean[] commentChars = new boolean[sql.length()];
		State state = State.CODE;
		int blockDepth = 0;

		for (int index = 0; index < sql.length(); index++) {

			char current = sql.charAt(index);

			switch (state) {

			case CODE:

				if (current == '\'') {
					state = State.STRING;
				} else if (current == '-' && index + 1 < sql.length() && sql.charAt(index + 1) == '-') {
					state = State.LINE_COMMENT;
					markComment(commentChars, index);
					markComment(commentChars, index + 1);
					index++;
				} else if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
					state = State.BLOCK_COMMENT;
					blockDepth = 1;
					markComment(commentChars, index);
					markComment(commentChars, index + 1);
					index++;
				}

				break;

			case STRING:

				if (current == '\'') {

					if (index + 1 < sql.length() && sql.charAt(index + 1) == '\'') {
						index++;
					} else {
						state = State.CODE;
					}
				}

				break;

			case LINE_COMMENT:

				markComment(commentChars, index);

				if (current == '\n') {
					state = State.CODE;
				}

				break;

			case BLOCK_COMMENT:

				markComment(commentChars, index);

				if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
					markComment(commentChars, index + 1);
					blockDepth++;
					index++;
				} else if (current == '*' && index + 1 < sql.length() && sql.charAt(index + 1) == '/') {
					markComment(commentChars, index + 1);
					blockDepth--;
					index++;

					if (blockDepth == 0) {
						state = State.CODE;
					}
				}

				break;

			default:
				break;
			}
		}

		return commentChars;
	}

	static int[] lineStarts(String sql) {

		int lineCount = 1;

		for (int index = 0; index < sql.length(); index++) {

			if (sql.charAt(index) == '\n') {
				lineCount++;
			}
		}

		int[] starts = new int[lineCount];
		int line = 1;

		for (int index = 0; index < sql.length(); index++) {

			if (sql.charAt(index) == '\n') {
				starts[line++] = index + 1;
			}
		}

		return starts;
	}

	static boolean isFullCommentLine(String line, boolean[] commentChars, int lineStartOffset) {

		String trimmed = line.trim();

		if (trimmed.isEmpty()) {
			return false;
		}

		if (trimmed.startsWith("--")) {
			return true;
		}

		boolean hasNonWhitespace = false;

		for (int index = 0; index < line.length(); index++) {

			char current = line.charAt(index);

			if (Character.isWhitespace(current)) {
				continue;
			}

			hasNonWhitespace = true;
			int absoluteIndex = lineStartOffset + index;

			if (absoluteIndex >= commentChars.length || !commentChars[absoluteIndex]) {
				return false;
			}
		}

		return hasNonWhitespace;
	}

	static int firstNonWhitespaceColumn(String line) {

		for (int index = 0; index < line.length(); index++) {

			if (!Character.isWhitespace(line.charAt(index))) {
				return index + 1;
			}
		}

		return 1;
	}

	private static void markComment(boolean[] commentChars, int index) {

		if (index >= 0 && index < commentChars.length) {
			commentChars[index] = true;
		}
	}

	private enum State {
		CODE, STRING, LINE_COMMENT, BLOCK_COMMENT
	}
}
