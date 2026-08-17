package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.core.SqlToken;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

public final class TsqlFunctionInvocationRule implements SqlRule {

	private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-033",
			"Function Invocation & Built-in Function Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates function calls, detects misspelled built-in function names, unqualified scalar UDFs, and invalid function signatures."
	);

	public static final Set<String> BUILTIN_FUNCTIONS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			// Conversion
			"CAST", "TRY_CAST", "CONVERT", "TRY_CONVERT", "PARSE", "TRY_PARSE",
			// String
			"ASCII", "CHAR", "CHARINDEX", "CONCAT", "CONCAT_WS", "DIFFERENCE", "FORMAT",
			"LEFT", "LEN", "DATALENGTH", "LOWER", "LTRIM", "NCHAR", "PATINDEX", "QUOTENAME", "REPLACE",
			"REPLICATE", "REVERSE", "RIGHT", "RTRIM", "SOUNDEX", "SPACE", "STR",
			"STRING_AGG", "STRING_ESCAPE", "STRING_SPLIT", "STUFF", "SUBSTRING", "TRANSLATE",
			"TRIM", "UNICODE", "UPPER",
			// Date & Time
			"CURRENT_TIMESTAMP", "DATEADD", "DATEDIFF", "DATEDIFF_BIG", "DATEFROMPARTS",
			"DATENAME", "DATEPART", "DATETIME2FROMPARTS", "DATETIMEFROMPARTS",
			"DATETIMEOFFSETFROMPARTS", "DAY", "EOMONTH", "GETDATE", "GETUTCDATE", "ISDATE",
			"MONTH", "SMALLDATETIMEFROMPARTS", "SWITCHOFFSET", "SYSDATETIME",
			"SYSDATETIMEOFFSET", "SYSUTCDATETIME", "TIMEFROMPARTS", "TODATETIMEOFFSET", "YEAR",
			// Logical & Null Handling
			"CHOOSE", "IIF", "COALESCE", "ISNULL", "NULLIF",
			// Mathematical
			"ABS", "ACOS", "ASIN", "ATAN", "ATN2", "CEILING", "COS", "COT", "DEGREES",
			"EXP", "FLOOR", "LOG", "LOG10", "PI", "POWER", "RADIANS", "RAND", "ROUND",
			"SIGN", "SIN", "SQRT", "SQUARE", "TAN",
			// Aggregate & Ranking / Window
			"APPROX_COUNT_DISTINCT", "AVG", "CHECKSUM_AGG", "COUNT", "COUNT_BIG", "GROUPING",
			"GROUPING_ID", "MAX", "MIN", "SUM", "VAR", "VARP", "STDEV", "STDEVP",
			"ROW_NUMBER", "RANK", "DENSE_RANK", "NTILE", "LAG", "LEAD", "FIRST_VALUE",
			"LAST_VALUE", "PERCENT_RANK", "CUME_DIST", "PERCENTILE_CONT", "PERCENTILE_DISC",
			// Error Handling
			"ERROR_NUMBER", "ERROR_MESSAGE", "ERROR_SEVERITY", "ERROR_STATE", "ERROR_PROCEDURE",
			"ERROR_LINE", "XACT_STATE",
			// Security, Metadata & System
			"APP_NAME", "COL_LENGTH", "COL_NAME", "COLUMNPROPERTY", "DATABASEPROPERTYEX",
			"DB_ID", "DB_NAME", "FILE_ID", "FILE_IDEX", "FILE_NAME", "FILEGROUP_ID",
			"FILEGROUP_NAME", "FILEGROUPPROPERTY", "FILEPROPERTY", "FULLTEXTCATALOGPROPERTY",
			"FULLTEXTSERVICEPROPERTY", "INDEXKEY_PROPERTY", "INDEXPROPERTY", "OBJECT_DEFINITION",
			"OBJECT_ID", "OBJECT_NAME", "OBJECT_SCHEMA_NAME", "OBJECTPROPERTY",
			"OBJECTPROPERTYEX", "ORIGINAL_DB_NAME", "ORIGINAL_LOGIN", "PARSENAME", "SCHEMA_ID",
			"SCHEMA_NAME", "SCOPE_IDENTITY", "SERVERPROPERTY", "SUSER_ID", "SUSER_NAME",
			"SUSER_SID", "SUSER_SNAME", "TYPE_ID", "TYPE_NAME", "TYPEPROPERTY", "USER_ID",
			"USER_NAME", "CURRENT_USER", "SESSION_USER", "SYSTEM_USER", "USER", "HOST_NAME", "HOST_ID",
			"IDENT_CURRENT", "IDENT_INCR", "IDENT_SEED", "IDENTITY", "NEWID", "NEWSEQUENTIALID",
			"SESSION_CONTEXT", "CONTEXT_INFO", "ISNUMERIC", "CHECKSUM", "BINARY_CHECKSUM",
			"HASHBYTES", "COMPRESS", "DECOMPRESS", "TRIGGER_NESTLEVEL", "EVENTDATA",
			"CURSOR_STATUS", "STATS_DATE", "INDEX_COL", "DATABASE_PRINCIPAL_ID", "ROWCOUNT_BIG",
			"MIN_ACTIVE_ROWVERSION",
			"ISJSON", "JSON_VALUE", "JSON_QUERY", "JSON_MODIFY", "JSON_PATH_EXISTS",
			"OPENJSON", "OPENROWSET", "OPENQUERY", "OPENDATASOURCE", "OPENXML",
			"FREETEXT", "CONTAINS", "FREETEXTTABLE", "CONTAINSTABLE", "CHANGETABLE"
	)));

	private static final Set<String> NON_FUNCTION_CALL_KEYWORDS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"SELECT", "FROM", "WHERE", "JOIN", "INTO", "VALUES", "IN", "EXISTS", "AND", "OR", "NOT",
			"CASE", "WHEN", "THEN", "ELSE", "END", "IF", "WHILE", "AS", "ON", "WITH", "SET",
			"PRIMARY", "FOREIGN", "KEY", "CONSTRAINT", "CHECK", "UNIQUE", "DEFAULT", "INDEX",
			"TABLE", "VIEW", "PROCEDURE", "PROC", "FUNCTION", "TRIGGER", "EXEC", "EXECUTE",
			"BEGIN", "COMMIT", "ROLLBACK", "RETURN", "THROW", "RAISERROR", "TOP", "OVER", "OUTPUT"
	)));

	private static final Map<String, String> COMMON_TYPO_SUGGESTIONS;
	static {
		Map<String, String> map = new HashMap<String, String>();
		map.put("TRY_CONVER", "TRY_CONVERT");
		map.put("CONVER", "CONVERT");
		map.put("COALESC", "COALESCE");
		map.put("ISNUL", "ISNULL");
		map.put("IS_NULL", "ISNULL");
		map.put("NVL", "ISNULL or COALESCE");
		map.put("IFNULL", "ISNULL");
		map.put("DECODE", "CASE or IIF");
		map.put("SUBSTR", "SUBSTRING");
		map.put("LENGTH", "LEN");
		map.put("SYSDATE", "GETDATE() or SYSDATETIME()");
		map.put("NOW", "GETDATE()");
		map.put("TRUNC", "FLOOR or ROUND");
		map.put("TO_CHAR", "FORMAT or CONVERT");
		map.put("TO_DATE", "CONVERT or PARSE");
		map.put("TO_NUMBER", "CONVERT or TRY_CONVERT");
		map.put("DATEADDD", "DATEADD");
		map.put("DATEDIF", "DATEDIFF");
		map.put("STR_TO_DATE", "CONVERT or PARSE");
		map.put("ROWNUM", "ROW_NUMBER() OVER (ORDER BY ...)");
		COMMON_TYPO_SUGGESTIONS = Collections.unmodifiableMap(map);
	}

	private static final Set<String> OBJECT_PRECEDING_KEYWORDS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"INTO", "TABLE", "VIEW", "PROCEDURE", "PROC", "FUNCTION", "TRIGGER", "INDEX", "CONSTRAINT",
			"TYPE", "SCHEMA", "SEQUENCE", "SYNONYM", "DATABASE", "CREATE", "ALTER", "DROP", "TRUNCATE",
			"FROM", "JOIN", "UPDATE", "DELETE", "MERGE", "WITH", "ON"
	)));

	@Override
	public RuleDescriptor descriptor() {
		return DESCRIPTOR;
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);

			if (token.getKind() != SqlToken.TokenKind.WORD) {
				continue;
			}

			String rawName = token.getText();

			// Variables (@var) and temp tables (#temp) are not function calls
			if (rawName.startsWith("@") || rawName.startsWith("#")) {
				continue;
			}

			// Check if token is followed by '('
			if (i + 1 >= tokens.size() || !"(".equals(tokens.get(i + 1).getText())) {
				continue;
			}

			// Check if token is preceded by '.' (schema qualification like dbo.myFunc or table.col)
			if (i > 0 && ".".equals(tokens.get(i - 1).getText())) {
				continue;
			}

			// Check if preceded by object/table context keywords (e.g. INSERT INTO myTable (, CREATE TABLE myTable ()
			if (isPrecededByObjectKeyword(tokens, i)) {
				continue;
			}

			String upper = TsqlSyntaxSupport.normalizeIdentifier(rawName);

			// If it's a known data type like NUMERIC(18,2) or VARCHAR(50), it's a type specification, not a function call
			if (TsqlSyntaxSupport.isValidDataType(upper)) {
				continue;
			}

			// If it's a keyword like VALUES(1,2), IN(1,2), EXISTS(SELECT 1), TOP(10), etc.
			if (NON_FUNCTION_CALL_KEYWORDS.contains(upper)) {
				continue;
			}

			// If it's in built-in functions catalog
			if (BUILTIN_FUNCTIONS.contains(upper)) {
				// Validate built-in function signature
				inspectBuiltinSignature(context, tokens, i, upper, issues);
				continue;
			}

			// If it's not a built-in function, data type, or keyword, and is NOT schema-qualified
			// In Microsoft SQL Server, scalar UDFs must be schema-qualified (e.g. dbo.func)
			String suggestion = COMMON_TYPO_SUGGESTIONS.get(upper);
			if (suggestion == null) {
				suggestion = findCloseMatch(upper);
			}

			String recommendation = suggestion != null
					? "Check spelling: replace '" + rawName + "' with '" + suggestion + "', or if calling a custom function, prefix it with its schema name (e.g. dbo." + rawName + "(...))."
					: "In SQL Server, scalar user-defined functions must be invoked with a schema name (e.g. dbo." + rawName + "(...)). If this is intended to be a built-in function, verify the spelling.";

			issues.add(new SqlIssue(
					DESCRIPTOR.getId(),
					DESCRIPTOR.getDefaultSeverity(),
					DESCRIPTOR.getType(),
					"Unrecognized function or unqualified scalar UDF '" + rawName + "'",
					"'" + rawName + "' is not a recognized built-in function name in SQL Server. Scalar user-defined functions must be called with a schema prefix (e.g. dbo." + rawName + ").",
					recommendation,
					token.getLine(),
					token.getColumn(),
					context.snippetForLine(token.getLine())
			));
		}

		return issues;
	}

	private boolean isPrecededByObjectKeyword(List<SqlToken> tokens, int currentIdx) {
		int count = 0;
		for (int k = currentIdx - 1; k >= 0 && count < 4; k--) {
			SqlToken tok = tokens.get(k);
			String text = tok.getText();
			String upper = tok.upper();

			// If we hit an expression starter, we are definitely in an expression
			if ("AS".equals(upper) || "=".equals(text) || "SELECT".equals(upper)
					|| "WHERE".equals(upper) || "SET".equals(upper) || "VALUES".equals(upper)
					|| "THEN".equals(upper) || "ELSE".equals(upper) || "RETURN".equals(upper)
					|| "AND".equals(upper) || "OR".equals(upper) || "NOT".equals(upper)
					|| "+".equals(text) || "-".equals(text) || "*".equals(text) || "/".equals(text)
					|| "(".equals(text) || ")".equals(text) || ";".equals(text) || ",".equals(text)) {
				return false;
			}

			if (OBJECT_PRECEDING_KEYWORDS.contains(upper)) {
				return true;
			}

			if (!".".equals(text)) {
				count++;
			}
		}
		return false;
	}

	private void inspectBuiltinSignature(AnalysisContext context, List<SqlToken> tokens, int funcTokenIdx, String funcName, List<SqlIssue> issues) {
		SqlToken funcToken = tokens.get(funcTokenIdx);
		int openParenIdx = funcTokenIdx + 1;
		int closeParenIdx = findMatchingParen(tokens, openParenIdx);

		if (closeParenIdx == -1) {
			return; // Handled by lexical delimiter rule
		}

		List<List<SqlToken>> arguments = splitArguments(tokens, openParenIdx + 1, closeParenIdx);

		if ("CONVERT".equals(funcName) || "TRY_CONVERT".equals(funcName)) {
			// First argument must be a valid SQL Server data type
			if (arguments.isEmpty()) {
				issues.add(new SqlIssue(
						DESCRIPTOR.getId(),
						DESCRIPTOR.getDefaultSeverity(),
						DESCRIPTOR.getType(),
						"Missing arguments in " + funcName,
						funcName + " requires at least 2 arguments: " + funcName + "(data_type, expression [, style]).",
						"Specify a data type and expression (e.g. " + funcName + "(NUMERIC(18,2), col)).",
						funcToken.getLine(),
						funcToken.getColumn(),
						context.snippetForLine(funcToken.getLine())
				));
			} else {
				List<SqlToken> firstArg = arguments.get(0);
				if (!isValidDataTypeArgument(firstArg)) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Invalid data type in " + funcName,
							"The first argument to " + funcName + " must be a valid SQL Server data type.",
							"Specify a valid data type as the first argument (e.g. NUMERIC(18,2), INT, VARCHAR(100), DATE).",
							firstArg.get(0).getLine(),
							firstArg.get(0).getColumn(),
							context.snippetForLine(firstArg.get(0).getLine())
					));
				}
				if (arguments.size() < 2) {
					issues.add(new SqlIssue(
							DESCRIPTOR.getId(),
							DESCRIPTOR.getDefaultSeverity(),
							DESCRIPTOR.getType(),
							"Missing expression in " + funcName,
							funcName + " requires an expression to convert as the second argument.",
							"Add the expression to convert: " + funcName + "(data_type, expression).",
							funcToken.getLine(),
							funcToken.getColumn(),
							context.snippetForLine(funcToken.getLine())
					));
				}
			}
		} else if ("CAST".equals(funcName) || "TRY_CAST".equals(funcName)) {
			boolean hasAs = false;
			for (int k = openParenIdx + 1; k < closeParenIdx; k++) {
				if ("AS".equals(tokens.get(k).upper())) {
					hasAs = true;
					break;
				}
			}
			if (!hasAs) {
				issues.add(new SqlIssue(
						DESCRIPTOR.getId(),
						DESCRIPTOR.getDefaultSeverity(),
						DESCRIPTOR.getType(),
						"Missing 'AS' in " + funcName,
						funcName + " syntax is " + funcName + "(expression AS data_type).",
						"Use 'AS <data_type>' inside " + funcName + " (e.g. " + funcName + "(col AS INT)).",
						funcToken.getLine(),
						funcToken.getColumn(),
						context.snippetForLine(funcToken.getLine())
				));
			}
		} else if ("ISNULL".equals(funcName) && arguments.size() != 2) {
			issues.add(new SqlIssue(
					DESCRIPTOR.getId(),
					DESCRIPTOR.getDefaultSeverity(),
					DESCRIPTOR.getType(),
					"Invalid argument count for ISNULL",
					"The ISNULL function requires exactly 2 arguments (check_expression, replacement_value), found " + arguments.size() + ".",
					"Provide exactly 2 arguments: ISNULL(col, defaultValue).",
					funcToken.getLine(),
					funcToken.getColumn(),
					context.snippetForLine(funcToken.getLine())
			));
		} else if ("IIF".equals(funcName) && arguments.size() != 3) {
			issues.add(new SqlIssue(
					DESCRIPTOR.getId(),
					DESCRIPTOR.getDefaultSeverity(),
					DESCRIPTOR.getType(),
					"Invalid argument count for IIF",
					"The IIF function requires exactly 3 arguments (boolean_expression, true_value, false_value), found " + arguments.size() + ".",
					"Provide 3 arguments: IIF(condition, trueVal, falseVal).",
					funcToken.getLine(),
					funcToken.getColumn(),
					context.snippetForLine(funcToken.getLine())
			));
		} else if ("REPLACE".equals(funcName) && arguments.size() != 3) {
			issues.add(new SqlIssue(
					DESCRIPTOR.getId(),
					DESCRIPTOR.getDefaultSeverity(),
					DESCRIPTOR.getType(),
					"Invalid argument count for REPLACE",
					"The REPLACE function requires exactly 3 arguments (string_expression, string_pattern, string_replacement), found " + arguments.size() + ".",
					"Provide 3 arguments: REPLACE(str, findStr, replaceStr).",
					funcToken.getLine(),
					funcToken.getColumn(),
					context.snippetForLine(funcToken.getLine())
			));
		}
	}

	private boolean isValidDataTypeArgument(List<SqlToken> tokens) {
		if (tokens.isEmpty()) return false;
		String first = TsqlSyntaxSupport.normalizeIdentifier(tokens.get(0).getText());
		return TsqlSyntaxSupport.isValidDataType(first);
	}

	private int findMatchingParen(List<SqlToken> tokens, int openIdx) {
		int depth = 1;
		for (int i = openIdx + 1; i < tokens.size(); i++) {
			String text = tokens.get(i).getText();
			if ("(".equals(text)) depth++;
			else if (")".equals(text)) {
				depth--;
				if (depth == 0) return i;
			}
		}
		return -1;
	}

	private List<List<SqlToken>> splitArguments(List<SqlToken> tokens, int startIdx, int endIdx) {
		List<List<SqlToken>> args = new ArrayList<List<SqlToken>>();
		List<SqlToken> current = new ArrayList<SqlToken>();
		int parenDepth = 0;

		for (int i = startIdx; i < endIdx; i++) {
			SqlToken tok = tokens.get(i);
			String text = tok.getText();
			if ("(".equals(text)) parenDepth++;
			else if (")".equals(text)) parenDepth = Math.max(0, parenDepth - 1);

			if (parenDepth == 0 && ",".equals(text)) {
				if (!current.isEmpty()) {
					args.add(new ArrayList<SqlToken>(current));
					current.clear();
				}
			} else {
				current.add(tok);
			}
		}
		if (!current.isEmpty()) {
			args.add(current);
		}
		return args;
	}

	private String findCloseMatch(String target) {
		int minDistance = Integer.MAX_VALUE;
		String bestMatch = null;

		for (String candidate : BUILTIN_FUNCTIONS) {
			int dist = levenshtein(target, candidate);
			if (dist <= 2 && dist < minDistance) {
				minDistance = dist;
				bestMatch = candidate;
			}
		}
		return bestMatch;
	}

	private int levenshtein(String a, String b) {
		int[] costs = new int[b.length() + 1];
		for (int j = 0; j < costs.length; j++) costs[j] = j;
		for (int i = 1; i <= a.length(); i++) {
			costs[0] = i;
			int nw = i - 1;
			for (int j = 1; j <= b.length(); j++) {
				int cj = Math.min(1 + Math.min(costs[j], costs[j - 1]),
						a.charAt(i - 1) == b.charAt(j - 1) ? nw : nw + 1);
				nw = costs[j];
				costs[j] = cj;
			}
		}
		return costs[b.length()];
	}
}
