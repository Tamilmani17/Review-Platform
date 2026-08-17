package com.newgen.tsqlanalyzer.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class AnalysisContext {

	private final String originalSql;
	private final String codeOnly;
	private final String commentsRemoved;
	private final String[] originalLines;
	private final int[] lineStarts;
	private final List<SqlToken> tokens;

	public AnalysisContext(String sql) {
		this.originalSql = normalizeNewlines(sql);

		SqlMasker.MaskedSql masked = SqlMasker.mask(originalSql);
		this.codeOnly = masked.getCodeOnly();
		this.commentsRemoved = masked.getCommentsRemoved();

		this.originalLines = originalSql.split("\\n", -1);
		this.lineStarts = buildLineStarts(originalSql);

		this.tokens = Collections.unmodifiableList(tokenize());
	}

	public String getOriginalSql() {
		return originalSql;
	}

	public String getCodeOnly() {
		return codeOnly;
	}

	public String getCommentsRemoved() {
		return commentsRemoved;
	}

	public List<SqlToken> getTokens() {
		return tokens;
	}

	public int lineOf(int offset) {
		int low = 0;
		int high = lineStarts.length - 1;

		while (low <= high) {
			int middle = (low + high) >>> 1;

			if (lineStarts[middle] <= offset) {
				low = middle + 1;
			} else {
				high = middle - 1;
			}
		}

		return Math.max(1, high + 1);
	}

	public int columnOf(int offset) {
		int line = lineOf(offset);
		return Math.max(1, offset - lineStarts[line - 1] + 1);
	}

	public String snippetAt(int offset) {
		return snippetForLine(lineOf(offset));
	}

	public String snippetForLine(int oneBasedLine) {

		if (oneBasedLine < 1 || oneBasedLine > originalLines.length) {
			return "";
		}

		String line = originalLines[oneBasedLine - 1].trim();

		return line.length() <= 240 ? line : line.substring(0, 237) + "...";
	}

	private List<SqlToken> tokenize() {

		List<SqlToken> result = new ArrayList<SqlToken>();

		int index = 0;

		while (index < codeOnly.length()) {

			char current = codeOnly.charAt(index);

			if (Character.isWhitespace(current)) {
				index++;
				continue;
			}

			int start = index;
			SqlToken.TokenKind kind;

			if (current == '[') {

				index++;

				while (index < codeOnly.length()) {

					if (codeOnly.charAt(index) == ']') {

						if (index + 1 < codeOnly.length() && codeOnly.charAt(index + 1) == ']') {

							index += 2;
							continue;
						}

						index++;
						break;
					}

					index++;
				}

				kind = SqlToken.TokenKind.WORD;

			} else if (current == '@') {

				index++;

				while (index < codeOnly.length() && isWordPart(codeOnly.charAt(index))) {
					index++;
				}

				kind = SqlToken.TokenKind.VARIABLE;

			} else if (Character.isLetter(current) || current == '_' || current == '#') {

				index++;

				while (index < codeOnly.length() && isWordPart(codeOnly.charAt(index))) {
					index++;
				}

				kind = SqlToken.TokenKind.WORD;

			} else if (Character.isDigit(current)) {

				index++;

				while (index < codeOnly.length()
						&& (Character.isDigit(codeOnly.charAt(index)) || codeOnly.charAt(index) == '.')) {
					index++;
				}

				kind = SqlToken.TokenKind.NUMBER;

			} else {

				index++;
				kind = SqlToken.TokenKind.SYMBOL;
			}

			result.add(new SqlToken(codeOnly.substring(start, index), start, lineOf(start), columnOf(start), kind));
		}

		return result;
	}

	private static boolean isWordPart(char value) {

		return Character.isLetterOrDigit(value) || value == '_' || value == '$' || value == '#' || value == '@';
	}

	private static int[] buildLineStarts(String sql) {

		int lines = 1;

		for (int index = 0; index < sql.length(); index++) {

			if (sql.charAt(index) == '\n') {
				lines++;
			}
		}

		int[] starts = new int[lines];

		int line = 1;

		for (int index = 0; index < sql.length(); index++) {

			if (sql.charAt(index) == '\n') {
				starts[line++] = index + 1;
			}
		}

		return starts;
	}

	private static String normalizeNewlines(String sql) {

		return sql.replace("\r\n", "\n").replace('\r', '\n');
	}
}