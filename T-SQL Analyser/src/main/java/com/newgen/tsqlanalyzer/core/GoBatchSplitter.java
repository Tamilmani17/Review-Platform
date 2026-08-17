package com.newgen.tsqlanalyzer.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/** Splits on SQL Server GO commands, while ignoring GO in comments and literals. */
public final class GoBatchSplitter {

	private static final Pattern GO_LINE = Pattern.compile("(?i)^\\s*GO(?:\\s+\\d+)?\\s*$");

	public List<SqlBatch> split(String sql) {
		String normalized = sql.replace("\r\n", "\n").replace('\r', '\n');
		String codeOnly = SqlMasker.mask(normalized).getCodeOnly();
		String[] sourceLines = normalized.split("\\n", -1);
		String[] codeLines = codeOnly.split("\\n", -1);
		List<SqlBatch> batches = new ArrayList<SqlBatch>();
		int batchStart = 0;

		for (int line = 0; line < sourceLines.length; line++) {
			// SqlMasker preserves newlines. Keep this fallback so malformed input can never
			// make batch detection fail with an array-index exception.
			String codeLine = line < codeLines.length ? codeLines[line] : sourceLines[line];
			if (GO_LINE.matcher(codeLine).matches()) {
				addBatch(batches, sourceLines, batchStart, line);
				batchStart = line + 1;
			}
		}
		addBatch(batches, sourceLines, batchStart, sourceLines.length);
		return Collections.unmodifiableList(batches);
	}

	private void addBatch(List<SqlBatch> batches, String[] lines, int from, int to) {
		StringBuilder sql = new StringBuilder();
		for (int line = from; line < to; line++) {
			if (line > from) sql.append('\n');
			sql.append(lines[line]);
		}
		if (!sql.toString().trim().isEmpty()) {
			batches.add(new SqlBatch(batches.size() + 1, from + 1, to, sql.toString()));
		}
	}
}
