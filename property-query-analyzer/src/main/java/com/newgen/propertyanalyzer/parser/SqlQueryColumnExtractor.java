package com.newgen.propertyanalyzer.parser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SqlQueryColumnExtractor {

	private static final Pattern AS_PATTERN = Pattern.compile("(?is).*\\bAS\\s+([\"'\\[]?[A-Za-z0-9_#$]+[\"'\\]]?)$");
	private static final Pattern TRAILING_IDENTIFIER = Pattern.compile("(?is).*?[\\s\\)\\]]([\"'\\[]?[A-Za-z0-9_#$]+[\"'\\]]?)$");

	public Set<String> extractOutputColumns(String sql) {
		Set<String> columns = new HashSet<String>();
		if (sql == null || sql.trim().isEmpty()) {
			return columns;
		}

		String cleanSql = stripSqlCommentsAndLiterals(sql);
		String selectClause = findTopLevelSelectClause(cleanSql);
		if (selectClause == null || selectClause.trim().isEmpty()) {
			return columns;
		}

		List<String> items = splitSelectItems(selectClause);
		for (String item : items) {
			String col = extractColumnNameOrAlias(item);
			if (col != null && !col.isEmpty()) {
				columns.add(normalizeCol(col));
			}
		}

		return columns;
	}

	private String findTopLevelSelectClause(String sql) {
		int index = 0;
		int len = sql.length();

		// If query starts with WITH ... AS (...), skip all CTE definitions to reach outer SELECT
		String trimmedUpper = sql.trim().toUpperCase(Locale.ROOT);
		if (trimmedUpper.startsWith("WITH")) {
			int withPos = findKeyword(sql, "WITH", 0);
			int searchStart = withPos + 4;
			int parenDepth = 0;
			boolean inCte = false;

			while (searchStart < len) {
				char c = sql.charAt(searchStart);
				if (c == '(') {
					parenDepth++;
					inCte = true;
				} else if (c == ')') {
					parenDepth--;
				} else if (parenDepth == 0 && inCte) {
					int selectPos = findKeyword(sql, "SELECT", searchStart);
					if (selectPos != -1) {
						index = selectPos;
						break;
					}
				}
				searchStart++;
			}
		}

		int selectIndex = findKeyword(sql, "SELECT", index);
		if (selectIndex == -1) {
			return null;
		}

		int afterSelect = selectIndex + 6;
		while (afterSelect < len && Character.isWhitespace(sql.charAt(afterSelect))) {
			afterSelect++;
		}

		// Skip DISTINCT if present
		if (matchWord(sql, afterSelect, "DISTINCT")) {
			afterSelect += 8;
			while (afterSelect < len && Character.isWhitespace(sql.charAt(afterSelect))) {
				afterSelect++;
			}
		}

		// Skip TOP <expr> if present
		if (matchWord(sql, afterSelect, "TOP")) {
			afterSelect += 3;
			while (afterSelect < len && Character.isWhitespace(sql.charAt(afterSelect))) {
				afterSelect++;
			}
			if (afterSelect < len && sql.charAt(afterSelect) == '(') {
				int depth = 1;
				afterSelect++;
				while (afterSelect < len && depth > 0) {
					if (sql.charAt(afterSelect) == '(') depth++;
					else if (sql.charAt(afterSelect) == ')') depth--;
					afterSelect++;
				}
			} else {
				while (afterSelect < len && Character.isDigit(sql.charAt(afterSelect))) {
					afterSelect++;
				}
			}
			while (afterSelect < len && Character.isWhitespace(sql.charAt(afterSelect))) {
				afterSelect++;
			}
		}

		// Find matching FROM clause at top-level
		int fromIndex = -1;
		int parenDepth = 0;
		int i = afterSelect;

		while (i < len) {
			char c = sql.charAt(i);
			if (c == '(') {
				parenDepth++;
			} else if (c == ')') {
				if (parenDepth > 0) parenDepth--;
			} else if (parenDepth == 0 && matchWord(sql, i, "FROM")) {
				fromIndex = i;
				break;
			}
			i++;
		}

		if (fromIndex == -1) {
			// Query might be `SELECT convert(VARCHAR, getdate(), 104) AS date` without FROM
			return sql.substring(afterSelect).trim();
		}

		return sql.substring(afterSelect, fromIndex).trim();
	}

	private List<String> splitSelectItems(String selectClause) {
		List<String> items = new ArrayList<String>();
		int start = 0;
		int parenDepth = 0;
		int len = selectClause.length();

		for (int i = 0; i < len; i++) {
			char c = selectClause.charAt(i);
			if (c == '(') {
				parenDepth++;
			} else if (c == ')') {
				if (parenDepth > 0) parenDepth--;
			} else if (c == ',' && parenDepth == 0) {
				items.add(selectClause.substring(start, i).trim());
				start = i + 1;
			}
		}

		if (start < len) {
			items.add(selectClause.substring(start).trim());
		}

		return items;
	}

	private String extractColumnNameOrAlias(String item) {
		if (item == null || item.trim().isEmpty()) {
			return null;
		}

		String trimmed = item.trim();

		// Case 1: ... AS alias
		Matcher asMatcher = AS_PATTERN.matcher(trimmed);
		if (asMatcher.matches()) {
			return asMatcher.group(1);
		}

		// Case 2: expression alias without AS (e.g. `substring(...) CITY` or `convert(...)INSTALMENT_DATE`)
		// Check if ends after closing paren with an identifier
		int lastCloseParen = trimmed.lastIndexOf(')');
		if (lastCloseParen != -1 && lastCloseParen < trimmed.length() - 1) {
			String trailing = trimmed.substring(lastCloseParen + 1).trim();
			if (!trailing.isEmpty() && isIdentifier(trailing)) {
				return trailing;
			}
		}

		// Case 3: Simple identifier or table.column or "alias" / [alias]
		if (trimmed.contains(".")) {
			String[] parts = trimmed.split("\\.");
			String lastPart = parts[parts.length - 1].trim();
			if (isIdentifier(lastPart)) {
				return lastPart;
			}
		}

		// Case 4: Trailing identifier after whitespace
		Matcher trailMatcher = TRAILING_IDENTIFIER.matcher(trimmed);
		if (trailMatcher.matches()) {
			String cand = trailMatcher.group(1);
			if (isIdentifier(cand)) {
				return cand;
			}
		}

		if (isIdentifier(trimmed)) {
			return trimmed;
		}

		return null;
	}

	private boolean isIdentifier(String text) {
		if (text == null) return false;
		String norm = normalizeCol(text);
		return norm.matches("^[A-Za-z0-9_#$]+$");
	}

	public static String normalizeCol(String col) {
		if (col == null) return "";
		String trimmed = col.trim();
		if ((trimmed.startsWith("\"") && trimmed.endsWith("\"")) || (trimmed.startsWith("'") && trimmed.endsWith("'"))) {
			trimmed = trimmed.substring(1, trimmed.length() - 1);
		}
		if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
			trimmed = trimmed.substring(1, trimmed.length() - 1);
		}
		return trimmed.trim().toUpperCase(Locale.ROOT);
	}

	private int findKeyword(String sql, String keyword, int start) {
		int len = sql.length();
		int kLen = keyword.length();
		for (int i = start; i <= len - kLen; i++) {
			if (matchWord(sql, i, keyword)) {
				return i;
			}
		}
		return -1;
	}

	private boolean matchWord(String sql, int offset, String word) {
		int len = sql.length();
		int wLen = word.length();
		if (offset + wLen > len) return false;
		if (offset > 0 && Character.isLetterOrDigit(sql.charAt(offset - 1))) return false;
		if (offset + wLen < len && Character.isLetterOrDigit(sql.charAt(offset + wLen))) return false;
		return sql.regionMatches(true, offset, word, 0, wLen);
	}

	private String stripSqlCommentsAndLiterals(String sql) {
		return sql;
	}
}
