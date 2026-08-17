package com.newgen.tsqlanalyzer.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.core.SqlToken;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;
import com.newgen.tsqlanalyzer.model.SqlIssue;

public final class TsqlDdlSyntaxRule implements SqlRule {

	private static final RuleDescriptor TABLE_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-020",
			"Table Definition (DDL) Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates CREATE/ALTER TABLE syntax, column definitions, data types, constraints, and column lists."
	);

	private static final RuleDescriptor INDEX_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-021",
			"Index Definition (DDL) Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates CREATE/ALTER/DROP INDEX syntax, target table, indexed columns, and INCLUDE clauses."
	);

	private static final RuleDescriptor VIEW_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-022",
			"View Definition (DDL) Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates CREATE/ALTER VIEW syntax, view query body, and restricts ORDER BY without TOP/OFFSET."
	);

	private static final RuleDescriptor TRIGGER_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-023",
			"Trigger Definition (DDL) Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates CREATE/ALTER TRIGGER syntax, target table/view, event actions, and body."
	);

	private static final RuleDescriptor OBJECT_DESCRIPTOR = new RuleDescriptor(
			"TSA-SYN-024",
			"Schema / Sequence / Synonym (DDL) Syntax Error",
			Severity.CRITICAL,
			IssueType.SYNTAX_ERROR,
			"Validates CREATE/ALTER/DROP syntax for Schemas, Sequences, Synonyms, and User-Defined Types."
	);

	private static final Set<String> DDL_STARTERS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"CREATE", "ALTER", "DROP"
	)));

	private static final Set<String> ALTER_TABLE_ACTIONS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"ADD", "DROP", "ALTER", "CHECK", "NOCHECK", "ENABLE", "DISABLE", "SWITCH", "REBUILD", "REORGANIZE", "SET", "WITH"
	)));

	private static final Set<String> TABLE_CONSTRAINT_KEYWORDS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
			"CONSTRAINT", "PRIMARY", "FOREIGN", "CHECK", "DEFAULT", "UNIQUE"
	)));

	@Override
	public RuleDescriptor descriptor() {
		return TABLE_DESCRIPTOR;
	}

	@Override
	public List<RuleDescriptor> descriptors() {
		return Arrays.asList(TABLE_DESCRIPTOR, INDEX_DESCRIPTOR, VIEW_DESCRIPTOR, TRIGGER_DESCRIPTOR, OBJECT_DESCRIPTOR);
	}

	@Override
	public List<SqlIssue> inspect(AnalysisContext context) {
		List<SqlIssue> issues = new ArrayList<SqlIssue>();
		List<SqlToken> tokens = context.getTokens();

		for (int i = 0; i < tokens.size(); i++) {
			SqlToken token = tokens.get(i);
			String upper = token.upper();

			if (!DDL_STARTERS.contains(upper)) {
				continue;
			}

			// Skip DROP or ALTER if it is an action clause of ALTER TABLE (e.g. ALTER TABLE t DROP COLUMN ...)
			if (("DROP".equals(upper) || "ALTER".equals(upper)) && TsqlSyntaxSupport.isAlterTableAction(tokens, i)) {
				continue;
			}

			// Advance past optional OR ALTER
			int objectKindIndex = i + 1;
			if (objectKindIndex + 1 < tokens.size() && "OR".equals(tokens.get(objectKindIndex).upper())
					&& "ALTER".equals(tokens.get(objectKindIndex + 1).upper())) {
				objectKindIndex += 2;
			}

			if (objectKindIndex >= tokens.size()) {
				continue;
			}

			String kind = tokens.get(objectKindIndex).upper();
			if ("TABLE".equals(kind)) {
				inspectTableDdl(context, tokens, i, objectKindIndex, issues);
			} else if ("INDEX".equals(kind) || "UNIQUE".equals(kind) || "CLUSTERED".equals(kind) || "NONCLUSTERED".equals(kind)) {
				inspectIndexDdl(context, tokens, i, objectKindIndex, issues);
			} else if ("VIEW".equals(kind)) {
				inspectViewDdl(context, tokens, i, objectKindIndex, issues);
			} else if ("TRIGGER".equals(kind)) {
				inspectTriggerDdl(context, tokens, i, objectKindIndex, issues);
			} else if ("SYNONYM".equals(kind) || "SEQUENCE".equals(kind) || "SCHEMA".equals(kind) || "TYPE".equals(kind)) {
				inspectOtherObjectDdl(context, tokens, i, objectKindIndex, issues);
			}
		}

		return issues;
	}

	private void inspectTableDdl(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int tableKeywordIndex, List<SqlIssue> issues) {
		String ddlVerb = tokens.get(ddlIndex).upper();
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, tableKeywordIndex + 1);

		int nameIndex = tableKeywordIndex + 1;
		if (nameIndex >= endBoundary || "(".equals(tokens.get(nameIndex).getText()) || ";".equals(tokens.get(nameIndex).getText())) {
			issues.add(new SqlIssue(
					TABLE_DESCRIPTOR.getId(),
					TABLE_DESCRIPTOR.getDefaultSeverity(),
					TABLE_DESCRIPTOR.getType(),
					"Missing table name in " + ddlVerb + " TABLE",
					ddlVerb + " TABLE statement is missing the table name.",
					"Specify the table name (e.g. " + ddlVerb + " TABLE dbo.Customer ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		// Advance past schema-qualified table name
		int afterName = nameIndex + 1;
		while (afterName < endBoundary && (".".equals(tokens.get(afterName).getText()) || (afterName > 0 && ".".equals(tokens.get(afterName - 1).getText())))) {
			afterName++;
		}

		if ("CREATE".equals(ddlVerb)) {
			if (afterName >= endBoundary || !"(".equals(tokens.get(afterName).getText())) {
				issues.add(new SqlIssue(
						TABLE_DESCRIPTOR.getId(),
						TABLE_DESCRIPTOR.getDefaultSeverity(),
						TABLE_DESCRIPTOR.getType(),
						"Missing column definitions in CREATE TABLE",
						"CREATE TABLE statement is missing column definitions in parentheses ().",
						"Provide column definitions inside parentheses (e.g. CREATE TABLE t (id INT, name VARCHAR(50))).",
						tokens.get(ddlIndex).getLine(),
						tokens.get(ddlIndex).getColumn(),
						context.snippetForLine(tokens.get(ddlIndex).getLine())
				));
			} else {
				// Validate column list inside parentheses
				inspectTableColumnList(context, tokens, afterName, endBoundary, issues);
			}
		} else if ("ALTER".equals(ddlVerb)) {
			inspectAlterTable(context, tokens, ddlIndex, afterName, endBoundary, issues);
		}
	}

	private void inspectAlterTable(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int afterName, int endBoundary, List<SqlIssue> issues) {
		if (afterName >= endBoundary || ";".equals(tokens.get(afterName).getText())) {
			issues.add(new SqlIssue(
					TABLE_DESCRIPTOR.getId(),
					TABLE_DESCRIPTOR.getDefaultSeverity(),
					TABLE_DESCRIPTOR.getType(),
					"Missing action in ALTER TABLE",
					"ALTER TABLE statement is missing the action (ADD, DROP, ALTER COLUMN, etc.).",
					"Specify an action (e.g. ALTER TABLE dbo.Customer ADD Active BIT NOT NULL).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		SqlToken actionToken = tokens.get(afterName);
		String actionUpper = actionToken.upper();

		if (!ALTER_TABLE_ACTIONS.contains(actionUpper)) {
			issues.add(new SqlIssue(
					TABLE_DESCRIPTOR.getId(),
					TABLE_DESCRIPTOR.getDefaultSeverity(),
					TABLE_DESCRIPTOR.getType(),
					"Missing 'ADD' keyword or invalid action in ALTER TABLE",
					"ALTER TABLE statement requires an action keyword (ADD, DROP, ALTER, CHECK, NOCHECK, ENABLE, DISABLE). Found unexpected identifier '" + actionToken.getText() + "'.",
					"Specify 'ADD " + actionToken.getText() + " ...' if adding a column or computed column, or use a valid ALTER TABLE action (ADD, DROP, ALTER, CHECK, ENABLE, DISABLE).",
					actionToken.getLine(),
					actionToken.getColumn(),
					context.snippetForLine(actionToken.getLine())
			));
			return;
		}

		if ("ADD".equals(actionUpper)) {
			inspectAlterTableAdd(context, tokens, afterName, endBoundary, issues);
		} else if ("DROP".equals(actionUpper)) {
			inspectAlterTableDrop(context, tokens, afterName, endBoundary, issues);
		} else if ("ALTER".equals(actionUpper)) {
			inspectAlterTableAlter(context, tokens, afterName, endBoundary, issues);
		}
	}

	private void inspectAlterTableAdd(AnalysisContext context, List<SqlToken> tokens, int addIndex, int endBoundary, List<SqlIssue> issues) {
		int nextIdx = addIndex + 1;
		if (nextIdx >= endBoundary || ";".equals(tokens.get(nextIdx).getText())) {
			issues.add(new SqlIssue(
					TABLE_DESCRIPTOR.getId(),
					TABLE_DESCRIPTOR.getDefaultSeverity(),
					TABLE_DESCRIPTOR.getType(),
					"Missing definition in ALTER TABLE ADD",
					"ALTER TABLE ADD clause is missing the column, computed column, or constraint definition.",
					"Specify column or constraint definition (e.g. ADD col INT, ADD col AS expr, or ADD CONSTRAINT fk...).",
					tokens.get(addIndex).getLine(),
					tokens.get(addIndex).getColumn(),
					context.snippetForLine(tokens.get(addIndex).getLine())
			));
			return;
		}

		// If parentheses are used: ADD (col1 INT, col2 INT)
		if ("(".equals(tokens.get(nextIdx).getText())) {
			inspectTableColumnList(context, tokens, nextIdx, endBoundary, issues);
			return;
		}

		// Validate single column definition or computed column
		int current = nextIdx;
		if ("COLUMN".equals(tokens.get(current).upper()) && current + 1 < endBoundary) {
			current++;
		}

		if (current < endBoundary && !";".equals(tokens.get(current).getText())) {
			String firstWord = tokens.get(current).upper();
			if (!TABLE_CONSTRAINT_KEYWORDS.contains(firstWord)) {
				// It's a column definition: colName [AS expr | type ...]
				int typeOrAsIdx = current + 1;
				if (typeOrAsIdx >= endBoundary || ";".equals(tokens.get(typeOrAsIdx).getText())) {
					issues.add(new SqlIssue(
							TABLE_DESCRIPTOR.getId(),
							TABLE_DESCRIPTOR.getDefaultSeverity(),
							TABLE_DESCRIPTOR.getType(),
							"Missing data type or AS expression for column " + tokens.get(current).getText(),
							"Column '" + tokens.get(current).getText() + "' in ALTER TABLE ADD is missing its data type or computed column 'AS' expression.",
							"Specify the data type or computed column expression (e.g. ADD " + tokens.get(current).getText() + " INT or ADD " + tokens.get(current).getText() + " AS ...).",
							tokens.get(current).getLine(),
							tokens.get(current).getColumn(),
							context.snippetForLine(tokens.get(current).getLine())
					));
				} else {
					String typeOrAs = tokens.get(typeOrAsIdx).upper();
					if ("AS".equals(typeOrAs)) {
						if (typeOrAsIdx + 1 >= endBoundary || ";".equals(tokens.get(typeOrAsIdx + 1).getText())) {
							issues.add(new SqlIssue(
									TABLE_DESCRIPTOR.getId(),
									TABLE_DESCRIPTOR.getDefaultSeverity(),
									TABLE_DESCRIPTOR.getType(),
									"Missing expression in computed column " + tokens.get(current).getText(),
									"Computed column '" + tokens.get(current).getText() + "' requires an expression after the 'AS' keyword.",
									"Provide an expression after AS (e.g. ADD " + tokens.get(current).getText() + " AS TRY_CONVERT(...)).",
									tokens.get(typeOrAsIdx).getLine(),
									tokens.get(typeOrAsIdx).getColumn(),
									context.snippetForLine(tokens.get(typeOrAsIdx).getLine())
							));
						}
					} else if (!TsqlSyntaxSupport.isValidDataType(tokens.get(typeOrAsIdx).getText())) {
						if (typeOrAsIdx + 1 < endBoundary && "(".equals(tokens.get(typeOrAsIdx + 1).getText())) {
							issues.add(new SqlIssue(
									TABLE_DESCRIPTOR.getId(),
									TABLE_DESCRIPTOR.getDefaultSeverity(),
									TABLE_DESCRIPTOR.getType(),
									"Missing 'AS' keyword before computed column expression",
									"Column '" + tokens.get(current).getText() + "' in ALTER TABLE ADD appears to define a computed column expression '" + tokens.get(typeOrAsIdx).getText() + "(...)' but is missing the 'AS' keyword.",
									"Add 'AS' before the expression: ADD " + tokens.get(current).getText() + " AS " + tokens.get(typeOrAsIdx).getText() + "(...).",
									tokens.get(typeOrAsIdx).getLine(),
									tokens.get(typeOrAsIdx).getColumn(),
									context.snippetForLine(tokens.get(typeOrAsIdx).getLine())
							));
						} else {
							issues.add(new SqlIssue(
									TABLE_DESCRIPTOR.getId(),
									TABLE_DESCRIPTOR.getDefaultSeverity(),
									TABLE_DESCRIPTOR.getType(),
									"Invalid data type or missing 'AS' for column " + tokens.get(current).getText(),
									"Unrecognized data type '" + tokens.get(typeOrAsIdx).getText() + "' for column '" + tokens.get(current).getText() + "'. If this is a computed column, the 'AS' keyword is required.",
									"Specify a valid MSSQL data type or add 'AS' for a computed column (e.g. ADD " + tokens.get(current).getText() + " INT or ADD " + tokens.get(current).getText() + " AS <expr>).",
									tokens.get(typeOrAsIdx).getLine(),
									tokens.get(typeOrAsIdx).getColumn(),
									context.snippetForLine(tokens.get(typeOrAsIdx).getLine())
							));
						}
					}
				}
			}
		}

		// Check for trailing comma before statement end
		int lastTokenIdx = endBoundary - 1;
		while (lastTokenIdx > addIndex && ";".equals(tokens.get(lastTokenIdx).getText())) {
			lastTokenIdx--;
		}
		if (lastTokenIdx > addIndex && ",".equals(tokens.get(lastTokenIdx).getText())) {
			issues.add(new SqlIssue(
					TABLE_DESCRIPTOR.getId(),
					TABLE_DESCRIPTOR.getDefaultSeverity(),
					TABLE_DESCRIPTOR.getType(),
					"Trailing comma in ALTER TABLE ADD definition",
					"A trailing comma was found at the end of the ALTER TABLE ADD clause.",
					"Remove the trailing comma after the column definition.",
					tokens.get(lastTokenIdx).getLine(),
					tokens.get(lastTokenIdx).getColumn(),
					context.snippetForLine(tokens.get(lastTokenIdx).getLine())
			));
		}
	}

	private void inspectAlterTableDrop(AnalysisContext context, List<SqlToken> tokens, int dropIndex, int endBoundary, List<SqlIssue> issues) {
		int nextIdx = dropIndex + 1;
		if (nextIdx >= endBoundary || ";".equals(tokens.get(nextIdx).getText())) {
			issues.add(new SqlIssue(
					TABLE_DESCRIPTOR.getId(),
					TABLE_DESCRIPTOR.getDefaultSeverity(),
					TABLE_DESCRIPTOR.getType(),
					"Missing target in ALTER TABLE DROP",
					"ALTER TABLE DROP clause is missing the target specification (COLUMN, CONSTRAINT, etc.).",
					"Specify what to drop (e.g. ALTER TABLE t DROP COLUMN col or ALTER TABLE t DROP CONSTRAINT fk).",
					tokens.get(dropIndex).getLine(),
					tokens.get(dropIndex).getColumn(),
					context.snippetForLine(tokens.get(dropIndex).getLine())
			));
		}
	}

	private void inspectAlterTableAlter(AnalysisContext context, List<SqlToken> tokens, int alterIndex, int endBoundary, List<SqlIssue> issues) {
		int nextIdx = alterIndex + 1;
		if (nextIdx >= endBoundary || ";".equals(tokens.get(nextIdx).getText())) {
			issues.add(new SqlIssue(
					TABLE_DESCRIPTOR.getId(),
					TABLE_DESCRIPTOR.getDefaultSeverity(),
					TABLE_DESCRIPTOR.getType(),
					"Missing column specification in ALTER TABLE ALTER",
					"ALTER TABLE ALTER clause is missing the COLUMN keyword or column name.",
					"Specify the column to alter (e.g. ALTER TABLE t ALTER COLUMN col INT NOT NULL).",
					tokens.get(alterIndex).getLine(),
					tokens.get(alterIndex).getColumn(),
					context.snippetForLine(tokens.get(alterIndex).getLine())
			));
		}
	}

	private void inspectTableColumnList(AnalysisContext context, List<SqlToken> tokens, int openParenIdx, int endBoundary, List<SqlIssue> issues) {
		int depth = 1;
		boolean empty = true;
		boolean lastWasComma = true;

		for (int i = openParenIdx + 1; i < endBoundary && depth > 0; i++) {
			SqlToken tok = tokens.get(i);
			String text = tok.getText();

			if ("(".equals(text)) {
				depth++;
				continue;
			}
			if (")".equals(text)) {
				depth--;
				if (depth == 0) {
					if (empty) {
						issues.add(new SqlIssue(
								TABLE_DESCRIPTOR.getId(),
								TABLE_DESCRIPTOR.getDefaultSeverity(),
								TABLE_DESCRIPTOR.getType(),
								"Empty column list in CREATE TABLE",
								"CREATE TABLE contains empty parentheses () with no columns defined.",
								"Define at least one column in the CREATE TABLE statement.",
								tok.getLine(),
								tok.getColumn(),
								context.snippetForLine(tok.getLine())
						));
					} else if (lastWasComma) {
						issues.add(new SqlIssue(
								TABLE_DESCRIPTOR.getId(),
								TABLE_DESCRIPTOR.getDefaultSeverity(),
								TABLE_DESCRIPTOR.getType(),
								"Trailing comma in table definition",
								"A trailing comma was found before the closing parenthesis in CREATE TABLE.",
								"Remove the trailing comma after the last column definition.",
								tok.getLine(),
								tok.getColumn(),
								context.snippetForLine(tok.getLine())
						));
					}
					break;
				}
			}

			if (depth == 1) {
				if (",".equals(text)) {
					lastWasComma = true;
				} else {
					empty = false;
					lastWasComma = false;
				}
			}
		}
	}

	private void inspectIndexDdl(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int startIdx, List<SqlIssue> issues) {
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, startIdx + 1);

		// Find INDEX keyword
		int indexKeywordIdx = startIdx;
		while (indexKeywordIdx < endBoundary && !"INDEX".equals(tokens.get(indexKeywordIdx).upper())) {
			indexKeywordIdx++;
		}

		if (indexKeywordIdx >= endBoundary) {
			return;
		}

		int nameIdx = indexKeywordIdx + 1;
		if (nameIdx >= endBoundary || "ON".equals(tokens.get(nameIdx).upper())) {
			issues.add(new SqlIssue(
					INDEX_DESCRIPTOR.getId(),
					INDEX_DESCRIPTOR.getDefaultSeverity(),
					INDEX_DESCRIPTOR.getType(),
					"Missing index name in CREATE/ALTER INDEX",
					"CREATE INDEX statement is missing the index name.",
					"Specify the index name (e.g. CREATE INDEX IX_Customer_Email ON ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		// Find ON clause
		boolean hasOn = false;
		for (int i = nameIdx + 1; i < endBoundary; i++) {
			if ("ON".equals(tokens.get(i).upper())) {
				hasOn = true;
				if (i + 1 >= endBoundary || "(".equals(tokens.get(i + 1).getText())) {
					issues.add(new SqlIssue(
							INDEX_DESCRIPTOR.getId(),
							INDEX_DESCRIPTOR.getDefaultSeverity(),
							INDEX_DESCRIPTOR.getType(),
							"Missing table in CREATE INDEX",
							"CREATE INDEX ON clause is missing the target table name.",
							"Specify target table name after ON (e.g. ON dbo.Customer (Email)).",
							tokens.get(i).getLine(),
							tokens.get(i).getColumn(),
							context.snippetForLine(tokens.get(i).getLine())
					));
				}
				break;
			}
		}

		if (!hasOn && "CREATE".equals(tokens.get(ddlIndex).upper())) {
			issues.add(new SqlIssue(
					INDEX_DESCRIPTOR.getId(),
					INDEX_DESCRIPTOR.getDefaultSeverity(),
					INDEX_DESCRIPTOR.getType(),
					"Missing ON clause in CREATE INDEX",
					"CREATE INDEX statement requires an 'ON <table> (columns)' clause.",
					"Add 'ON dbo.TableName (Column1, Column2)' to the CREATE INDEX statement.",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		}
	}

	private void inspectViewDdl(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int viewKeywordIdx, List<SqlIssue> issues) {
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, viewKeywordIdx + 1);

		int nameIdx = viewKeywordIdx + 1;
		if (nameIdx >= endBoundary || "AS".equals(tokens.get(nameIdx).upper())) {
			issues.add(new SqlIssue(
					VIEW_DESCRIPTOR.getId(),
					VIEW_DESCRIPTOR.getDefaultSeverity(),
					VIEW_DESCRIPTOR.getType(),
					"Missing view name in CREATE/ALTER VIEW",
					"View definition statement is missing the view name.",
					"Specify the view name (e.g. CREATE VIEW dbo.vCustomer AS SELECT ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		// Look for AS keyword
		int asIdx = -1;
		for (int i = nameIdx + 1; i < endBoundary; i++) {
			if ("AS".equals(tokens.get(i).upper())) {
				asIdx = i;
				break;
			}
		}

		if (asIdx == -1) {
			issues.add(new SqlIssue(
					VIEW_DESCRIPTOR.getId(),
					VIEW_DESCRIPTOR.getDefaultSeverity(),
					VIEW_DESCRIPTOR.getType(),
					"Missing AS keyword in VIEW definition",
					"VIEW definition must contain the 'AS' keyword before the query body.",
					"Add 'AS' before the SELECT query (e.g. CREATE VIEW v AS SELECT ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		} else {
			// Check if view contains an invalid ORDER BY without TOP or OFFSET
			inspectViewOrderBy(context, tokens, asIdx + 1, endBoundary, issues);
		}
	}

	private void inspectViewOrderBy(AnalysisContext context, List<SqlToken> tokens, int bodyStart, int endBoundary, List<SqlIssue> issues) {
		boolean hasTopOrOffset = false;
		int orderByIdx = -1;
		int parenDepth = 0;

		for (int i = bodyStart; i < endBoundary; i++) {
			SqlToken tok = tokens.get(i);
			String upper = tok.upper();

			if ("(".equals(tok.getText())) {
				parenDepth++;
				continue;
			}
			if (")".equals(tok.getText())) {
				parenDepth = Math.max(0, parenDepth - 1);
				continue;
			}

			if (parenDepth == 0) {
				if ("TOP".equals(upper) || "OFFSET".equals(upper)) {
					hasTopOrOffset = true;
				} else if ("ORDER".equals(upper) && i + 1 < endBoundary && "BY".equals(tokens.get(i + 1).upper())) {
					orderByIdx = i;
				}
			}
		}

		if (orderByIdx != -1 && !hasTopOrOffset) {
			issues.add(new SqlIssue(
					VIEW_DESCRIPTOR.getId(),
					VIEW_DESCRIPTOR.getDefaultSeverity(),
					VIEW_DESCRIPTOR.getType(),
					"ORDER BY clause in VIEW without TOP or OFFSET",
					"The ORDER BY clause is invalid in views unless TOP or OFFSET is also specified (MSSQL Error 1033).",
					"Remove the ORDER BY clause from the VIEW definition or include TOP / OFFSET.",
					tokens.get(orderByIdx).getLine(),
					tokens.get(orderByIdx).getColumn(),
					context.snippetForLine(tokens.get(orderByIdx).getLine())
			));
		}
	}

	private void inspectTriggerDdl(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int trigKeywordIdx, List<SqlIssue> issues) {
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, trigKeywordIdx + 1);

		int nameIdx = trigKeywordIdx + 1;
		if (nameIdx >= endBoundary || "ON".equals(tokens.get(nameIdx).upper())) {
			issues.add(new SqlIssue(
					TRIGGER_DESCRIPTOR.getId(),
					TRIGGER_DESCRIPTOR.getDefaultSeverity(),
					TRIGGER_DESCRIPTOR.getType(),
					"Missing trigger name in CREATE/ALTER TRIGGER",
					"Trigger statement is missing the trigger name.",
					"Specify the trigger name (e.g. CREATE TRIGGER trg_Audit ON dbo.Customer ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		boolean hasOn = false;
		boolean hasEvent = false;
		boolean hasAs = false;

		for (int i = nameIdx + 1; i < endBoundary; i++) {
			String upper = tokens.get(i).upper();
			if ("ON".equals(upper)) hasOn = true;
			if ("FOR".equals(upper) || "AFTER".equals(upper) || "INSTEAD".equals(upper)) hasEvent = true;
			if ("AS".equals(upper)) hasAs = true;
		}

		if (!hasOn) {
			issues.add(new SqlIssue(
					TRIGGER_DESCRIPTOR.getId(),
					TRIGGER_DESCRIPTOR.getDefaultSeverity(),
					TRIGGER_DESCRIPTOR.getType(),
					"Missing ON clause in TRIGGER",
					"CREATE TRIGGER requires an 'ON <table/view>' clause.",
					"Add 'ON <table>' to the trigger definition.",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		}

		if (!hasEvent) {
			issues.add(new SqlIssue(
					TRIGGER_DESCRIPTOR.getId(),
					TRIGGER_DESCRIPTOR.getDefaultSeverity(),
					TRIGGER_DESCRIPTOR.getType(),
					"Missing event in TRIGGER",
					"Trigger definition must specify timing and event (AFTER/FOR/INSTEAD OF INSERT, UPDATE, DELETE).",
					"Specify the trigger event (e.g. AFTER INSERT, UPDATE).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		}

		if (!hasAs) {
			issues.add(new SqlIssue(
					TRIGGER_DESCRIPTOR.getId(),
					TRIGGER_DESCRIPTOR.getDefaultSeverity(),
					TRIGGER_DESCRIPTOR.getType(),
					"Missing AS keyword in TRIGGER",
					"Trigger definition must contain the 'AS' keyword before the body.",
					"Add 'AS' before the trigger body BEGIN...END.",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
		}
	}

	private void inspectOtherObjectDdl(AnalysisContext context, List<SqlToken> tokens, int ddlIndex, int kindIdx, List<SqlIssue> issues) {
		String kind = tokens.get(kindIdx).upper();
		int endBoundary = TsqlSyntaxSupport.findNextStatementBoundary(tokens, kindIdx + 1);

		int nameIdx = kindIdx + 1;
		if (nameIdx >= endBoundary || ";".equals(tokens.get(nameIdx).getText())) {
			issues.add(new SqlIssue(
					OBJECT_DESCRIPTOR.getId(),
					OBJECT_DESCRIPTOR.getDefaultSeverity(),
					OBJECT_DESCRIPTOR.getType(),
					"Missing name in CREATE " + kind,
					"CREATE " + kind + " statement is missing the object name.",
					"Specify the object name (e.g. CREATE " + kind + " myName ...).",
					tokens.get(ddlIndex).getLine(),
					tokens.get(ddlIndex).getColumn(),
					context.snippetForLine(tokens.get(ddlIndex).getLine())
			));
			return;
		}

		if ("SYNONYM".equals(kind)) {
			boolean hasFor = false;
			for (int i = nameIdx + 1; i < endBoundary; i++) {
				if ("FOR".equals(tokens.get(i).upper())) {
					hasFor = true;
					if (i + 1 >= endBoundary || ";".equals(tokens.get(i + 1).getText())) {
						issues.add(new SqlIssue(
								OBJECT_DESCRIPTOR.getId(),
								OBJECT_DESCRIPTOR.getDefaultSeverity(),
								OBJECT_DESCRIPTOR.getType(),
								"Missing target in CREATE SYNONYM",
								"CREATE SYNONYM statement is missing the target object after FOR.",
								"Specify the target object after FOR (e.g. FOR dbo.TargetTable).",
								tokens.get(i).getLine(),
								tokens.get(i).getColumn(),
								context.snippetForLine(tokens.get(i).getLine())
						));
					}
					break;
				}
			}
			if (!hasFor) {
				issues.add(new SqlIssue(
						OBJECT_DESCRIPTOR.getId(),
						OBJECT_DESCRIPTOR.getDefaultSeverity(),
						OBJECT_DESCRIPTOR.getType(),
						"Missing FOR clause in CREATE SYNONYM",
						"CREATE SYNONYM requires a 'FOR <target_object>' clause.",
						"Add 'FOR <schema.target_object>' to the CREATE SYNONYM statement.",
						tokens.get(ddlIndex).getLine(),
						tokens.get(ddlIndex).getColumn(),
						context.snippetForLine(tokens.get(ddlIndex).getLine())
				));
			}
		}
	}
}
