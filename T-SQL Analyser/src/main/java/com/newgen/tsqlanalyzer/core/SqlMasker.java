package com.newgen.tsqlanalyzer.core;

public final class SqlMasker {

	private SqlMasker() {
	}

	public static class MaskedSql {

		private final String codeOnly;
		private final String commentsRemoved;

		public MaskedSql(String codeOnly, String commentsRemoved) {
			this.codeOnly = codeOnly;
			this.commentsRemoved = commentsRemoved;
		}

		public String getCodeOnly() {
			return codeOnly;
		}

		public String getCommentsRemoved() {
			return commentsRemoved;
		}
	}

	public static MaskedSql mask(String sql) {

		char[] codeOnly = sql.toCharArray();
		char[] commentsRemoved = sql.toCharArray();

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
					mask(codeOnly, commentsRemoved, index, true, true);
					mask(codeOnly, commentsRemoved, index + 1, true, true);
					index++;
				} else if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
					state = State.BLOCK_COMMENT;
					blockDepth = 1;
					mask(codeOnly, commentsRemoved, index, true, true);
					mask(codeOnly, commentsRemoved, index + 1, true, true);
					index++;
				}

				break;

			case STRING:

				if (current == '\'') {

					if (index + 1 < sql.length() && sql.charAt(index + 1) == '\'') {
						mask(codeOnly, commentsRemoved, index, true, false);
						mask(codeOnly, commentsRemoved, index + 1, true, false);
						index++;
					} else {
						state = State.CODE;
					}

				} else {
					mask(codeOnly, commentsRemoved, index, true, false);
				}

				break;

			case LINE_COMMENT:

				mask(codeOnly, commentsRemoved, index, true, true);

				if (current == '\n') {
					state = State.CODE;
				}

				break;

			case BLOCK_COMMENT:

				mask(codeOnly, commentsRemoved, index, true, true);

				if (current == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
					mask(codeOnly, commentsRemoved, index + 1, true, true);
					blockDepth++;
					index++;
				} else if (current == '*' && index + 1 < sql.length() && sql.charAt(index + 1) == '/') {
					mask(codeOnly, commentsRemoved, index + 1, true, true);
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

		return new MaskedSql(new String(codeOnly), new String(commentsRemoved));
	}

	private static void mask(char[] codeOnly, char[] commentsRemoved, int index, boolean maskCodeOnly,
			boolean maskCommentsRemoved) {
		// Offsets and line numbers must remain stable after masking. In particular, never
		// replace newline characters while processing multi-line comments.
		if (codeOnly[index] == '\n' || codeOnly[index] == '\r') {
			return;
		}

		if (maskCodeOnly) {
			codeOnly[index] = ' ';
		}

		if (maskCommentsRemoved) {
			commentsRemoved[index] = ' ';
		}
	}

	private enum State {
		CODE, STRING, LINE_COMMENT, BLOCK_COMMENT
	}
}
