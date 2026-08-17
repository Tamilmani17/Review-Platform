package com.newgen.tsqlanalyzer.rules;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.newgen.tsqlanalyzer.core.SqlToken;

public final class TsqlSyntaxSupport {

	private TsqlSyntaxSupport() {
	}

	public static final Set<String> MSSQL_DATA_TYPES = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"BIGINT", "INT", "INTEGER", "SMALLINT", "TINYINT", "BIT",
			"DECIMAL", "DEC", "NUMERIC", "MONEY", "SMALLMONEY",
			"FLOAT", "REAL",
			"DATE", "DATETIME", "DATETIME2", "SMALLDATETIME", "DATETIMEOFFSET", "TIME",
			"CHAR", "CHARACTER", "VARCHAR", "TEXT",
			"NCHAR", "NVARCHAR", "NTEXT",
			"BINARY", "VARBINARY", "IMAGE",
			"UNIQUEIDENTIFIER", "XML", "SQL_VARIANT",
			"HIERARCHYID", "GEOGRAPHY", "GEOMETRY",
			"SYSNAME", "ROWVERSION", "TIMESTAMP"
	)));

	public static final Set<String> TYPES_ALLOWING_LENGTH = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"CHAR", "CHARACTER", "VARCHAR", "NCHAR", "NVARCHAR", "BINARY", "VARBINARY",
			"DATETIME2", "DATETIMEOFFSET", "TIME"
	)));

	public static final Set<String> TYPES_ALLOWING_PRECISION_SCALE = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"DECIMAL", "DEC", "NUMERIC", "FLOAT"
	)));

	public static final Set<String> STATEMENT_STARTERS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"SELECT", "INSERT", "UPDATE", "DELETE", "MERGE",
			"CREATE", "ALTER", "DROP", "TRUNCATE",
			"DECLARE", "SET", "EXEC", "EXECUTE",
			"BEGIN", "COMMIT", "ROLLBACK", "SAVE",
			"IF", "WHILE", "RETURN", "THROW", "RAISERROR",
			"FETCH", "OPEN", "CLOSE", "DEALLOCATE",
			"GRANT", "REVOKE", "DENY", "USE", "PRINT", "GO", "WITH"
	)));

	public static String normalizeIdentifier(String text) {
		if (text == null) {
			return "";
		}
		String trimmed = text.trim();
		if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() >= 2) {
			trimmed = trimmed.substring(1, trimmed.length() - 1).replace("]]", "]");
		} else if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
			trimmed = trimmed.substring(1, trimmed.length() - 1);
		}
		return trimmed.toUpperCase(Locale.ENGLISH);
	}

	public static boolean isValidDataType(String typeName) {
		if (typeName == null || typeName.trim().isEmpty()) {
			return false;
		}
		String norm = normalizeIdentifier(typeName);
		return MSSQL_DATA_TYPES.contains(norm);
	}

	public static int skipParentheses(List<SqlToken> tokens, int openParenIndex) {
		if (openParenIndex >= tokens.size() || !"(".equals(tokens.get(openParenIndex).getText())) {
			return openParenIndex;
		}
		int depth = 1;
		int index = openParenIndex + 1;
		while (index < tokens.size() && depth > 0) {
			String text = tokens.get(index).getText();
			if ("(".equals(text)) {
				depth++;
			} else if (")".equals(text)) {
				depth--;
			}
			index++;
		}
		return index;
	}

	public static int findNextStatementBoundary(List<SqlToken> tokens, int startIndex) {
		int parenDepth = 0;
		for (int i = startIndex; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String text = token.getText();
			String upper = token.upper();

			if ("(".equals(text)) {
				parenDepth++;
				continue;
			}
			if (")".equals(text)) {
				parenDepth = Math.max(0, parenDepth - 1);
				continue;
			}
			if (parenDepth == 0) {
				if (";".equals(text) || "GO".equals(upper)) {
					return i;
				}
				if (i > startIndex) {
					if ("CREATE".equals(upper) || "TRUNCATE".equals(upper) || "GRANT".equals(upper)
							|| "REVOKE".equals(upper) || "DENY".equals(upper) || "USE".equals(upper)) {
						return i;
					}

					if ("ALTER".equals(upper) || "DROP".equals(upper)) {
						if (!isAlterTableAction(tokens, i)) {
							return i;
						}
					}

					String prevUpper = i > 0 ? tokens.get(i - 1).upper() : "";
					String prevText = i > 0 ? tokens.get(i - 1).getText() : "";

					if ("SELECT".equals(upper)) {
						if (!"FOR".equals(prevUpper) && !"AS".equals(prevUpper) && !"INTO".equals(prevUpper)
								&& !"UNION".equals(prevUpper) && !"EXCEPT".equals(prevUpper) && !"INTERSECT".equals(prevUpper)
								&& !"ALL".equals(prevUpper)) {
							return i;
						}
					} else if ("INSERT".equals(upper) || "UPDATE".equals(upper) || "DELETE".equals(upper)) {
						if (!"THEN".equals(prevUpper) && !"AFTER".equals(prevUpper) && !"FOR".equals(prevUpper)
								&& !"INSTEAD".equals(prevUpper) && !",".equals(prevText)) {
							return i;
						}
					} else if ("MERGE".equals(upper) || "DECLARE".equals(upper) || "EXEC".equals(upper)
							|| "EXECUTE".equals(upper) || "PRINT".equals(upper) || "THROW".equals(upper)
							|| "RAISERROR".equals(upper) || "RETURN".equals(upper) || "WHILE".equals(upper)
							|| "IF".equals(upper)) {
						return i;
					} else if ("SET".equals(upper)) {
						if (i + 1 < tokens.size()) {
							SqlToken next = tokens.get(i + 1);
							String nextUpper = next.upper();
							if (next.getText().startsWith("@") || nextUpper.startsWith("NOCOUNT") || nextUpper.startsWith("XACT_ABORT")
									|| nextUpper.startsWith("TRANSACTION") || nextUpper.startsWith("ANSI_")
									|| nextUpper.startsWith("QUOTED_") || nextUpper.startsWith("IDENTITY_")
									|| nextUpper.startsWith("DEADLOCK_") || nextUpper.startsWith("LOCK_TIMEOUT")
									|| nextUpper.startsWith("FMTONLY")) {
								return i;
							}
						}
					}
				}
			}
		}
		return tokens.size();
	}

	public static boolean isAlterTableAction(List<SqlToken> tokens, int index) {
		if (index <= 1) {
			return false;
		}
		int k = index - 1;
		while (k >= 0 && (".".equals(tokens.get(k).getText()) || (k < index - 1 && ".".equals(tokens.get(k + 1).getText())))) {
			k--;
		}
		if (k >= 0 && !"TABLE".equals(tokens.get(k).upper()) && !";".equals(tokens.get(k).getText())) {
			k--;
		}
		while (k >= 0 && (".".equals(tokens.get(k).getText()) || (k < index - 1 && ".".equals(tokens.get(k + 1).getText())))) {
			k--;
		}
		if (k >= 1 && "TABLE".equals(tokens.get(k).upper()) && "ALTER".equals(tokens.get(k - 1).upper())) {
			return true;
		}
		return false;
	}
}
