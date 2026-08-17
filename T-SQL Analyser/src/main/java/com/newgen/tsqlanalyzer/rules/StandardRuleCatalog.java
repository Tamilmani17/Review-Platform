package com.newgen.tsqlanalyzer.rules;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.Severity;

public final class StandardRuleCatalog {

	private StandardRuleCatalog() {
	}

	public static List<SqlRule> createRules() {
		return Arrays.asList(new NonSargablePredicateRule(), pattern(
				descriptor("TSA-PERF-002", "Leading-wildcard search", Severity.MAJOR, IssueType.PERFORMANCE,
						"A leading wildcard commonly prevents an index seek."),
				"(?i)\\bLIKE\\s+N?\\s*'\\s*%", PatternSqlRule.Source.COMMENTS_REMOVED, 0,
				"LIKE starts with %, so a normal B-tree index usually cannot seek to the first matching value.",
				"Use a prefix search when possible. For contains-search requirements, evaluate SQL Server full-text search."),
				pattern(descriptor("TSA-PERF-003", "SELECT * retrieves unnecessary columns", Severity.MINOR,
						IssueType.PERFORMANCE, "SELECT * increases I/O and creates a fragile result contract."),
						"(?i)\\bSELECT\\s+(?:TOP\\s*(?:\\([^)]*\\)|\\d+)\\s+)?(?:DISTINCT\\s+)?(?:[A-Za-z_][\\w$#]*\\s*\\.\\s*)?\\*",
						PatternSqlRule.Source.CODE_ONLY, 0,
						"The query requests every column, including columns the caller may not use.",
						"List only required columns to reduce I/O and protect callers from schema changes."),
				pattern(descriptor("TSA-PERF-004", "Cursor introduces row-by-row processing", Severity.MAJOR,
						IssueType.PERFORMANCE, "Cursors often scale poorly compared with set-based operations."),
						"(?i)\\bCURSOR\\b", PatternSqlRule.Source.CODE_ONLY, 0,
						"A cursor processes rows iteratively and can amplify CPU, locking, and execution time.",
						"Prefer a set-based INSERT, UPDATE, DELETE, window function, or staged table operation."),
				pattern(descriptor("TSA-PERF-005", "WHILE loop may scale linearly", Severity.MAJOR,
						IssueType.PERFORMANCE, "Loops deserve review when iteration count depends on table size."),
						"(?i)\\bWHILE\\b", PatternSqlRule.Source.CODE_ONLY, 0,
						"A WHILE loop may repeatedly query or modify data and produce RBAR behaviour.",
						"Replace data-dependent loops with set-based SQL where possible; otherwise enforce and document a safe bound."),
				pattern(descriptor("TSA-SEC-001", "Dynamic SQL is built through concatenation", Severity.CRITICAL,
						IssueType.VULNERABILITY, "Concatenated input in executable SQL can allow SQL injection."),
						"(?is)(?:\\b(?:SET|SELECT)\\s+@\\w*(?:SQL|QUERY|CMD|COMMAND|STMT)\\w*\\s*=\\s*[^;\\n]{0,500}\\+\\s*@\\w+|\\bEXEC(?:UTE)?\\s*\\(\\s*(?:N?\\s*'[^'\\n]*'\\s*\\+|@\\w+\\s*\\+))",
						PatternSqlRule.Source.COMMENTS_REMOVED, 0,
						"Executable SQL appears to be assembled with string concatenation.",
						"Use sys.sp_executesql with typed parameters. Allow-list identifiers that cannot be parameterized."),
				new UnsafeDmlRule(), new MissingNoLockRule(),
				pattern(descriptor("TSA-REL-003", "NOT IN subquery has nullable-value risk", Severity.MAJOR,
						IssueType.BUG,
						"A NULL returned by a NOT IN subquery can make the predicate UNKNOWN for all rows."),
						"(?i)\\bNOT\\s+IN\\s*\\(\\s*SELECT\\b", PatternSqlRule.Source.CODE_ONLY, 0,
						"NOT IN has surprising three-valued logic if the subquery can return NULL.",
						"Use NOT EXISTS with a correlated predicate, or prove and enforce that the subquery expression is NOT NULL."),
				new ProcedurePolicyRule(ProcedurePolicyRule.Policy.NOCOUNT,
						descriptor("TSA-MAINT-001", "Procedure does not enable NOCOUNT", Severity.MINOR,
								IssueType.CODE_SMELL,
								"Row-count messages add protocol chatter and can confuse some clients."),
						"The procedure declaration was found, but SET NOCOUNT ON was not detected.",
						"Add SET NOCOUNT ON near the start of the procedure body."),
				new ProcedurePolicyRule(ProcedurePolicyRule.Policy.TRANSACTION_TRY_CATCH,
						descriptor("TSA-REL-004", "Explicit transaction lacks TRY/CATCH", Severity.CRITICAL,
								IssueType.RELIABILITY,
								"Unhandled errors can leave a transaction open or partially handled."),
						"BEGIN TRANSACTION was detected without both a TRY and CATCH block in the procedure.",
						"Wrap the transaction in TRY/CATCH; in CATCH, roll back when XACT_STATE() <> 0 and then THROW."),
				new ProcedurePolicyRule(ProcedurePolicyRule.Policy.XACT_ABORT,
						descriptor("TSA-REL-005", "Explicit transaction lacks XACT_ABORT", Severity.MAJOR,
								IssueType.RELIABILITY,
								"Some run-time errors do not automatically roll back a transaction."),
						"BEGIN TRANSACTION was detected without SET XACT_ABORT ON.",
						"Add SET XACT_ABORT ON and retain explicit TRY/CATCH rollback handling."),
				pattern(descriptor("TSA-MAINT-002", "RAISERROR should be modernized", Severity.MINOR,
						IssueType.CODE_SMELL, "THROW provides the modern T-SQL exception mechanism."),
						"(?i)\\bRAISERROR\\s*\\(", PatternSqlRule.Source.CODE_ONLY, 0,
						"The procedure uses RAISERROR for exception propagation.",
						"Use THROW for new code. Validate severity/state behaviour before changing established error contracts."),
				pattern(descriptor("TSA-PERF-006", "FORMAT is expensive for row-level formatting", Severity.MINOR,
						IssueType.PERFORMANCE,
						"FORMAT uses CLR formatting and can consume significant CPU over many rows."),
						"(?i)\\bFORMAT\\s*\\(", PatternSqlRule.Source.CODE_ONLY, 0,
						"FORMAT is evaluated inside SQL Server and may be costly over large result sets.",
						"Return typed values and format in the application, or use a targeted native conversion when necessary."),
				pattern(descriptor("TSA-PERF-007", "Table variable requires cardinality review", Severity.MINOR,
						IssueType.PERFORMANCE,
						"Table-variable estimates and indexing choices can be poor for larger intermediate sets."),
						"(?i)\\bDECLARE\\s+@\\w+\\s+TABLE\\b", PatternSqlRule.Source.CODE_ONLY, 0,
						"A table variable is used; performance can degrade when it contains more than a small number of rows.",
						"Measure actual row counts and plans. Use a temporary table with appropriate indexes when estimates or joins are poor."),
				pattern(descriptor("TSA-MAINT-005", "PRINT statement should be removed", Severity.MINOR,
						IssueType.CODE_SMELL,
						"Debug PRINT statements generate network protocol chatter, slow down execution, and should be removed before deploying to production."),
						"(?i)\\bPRINT\\b\\s+", PatternSqlRule.Source.CODE_ONLY, 0,
						"A PRINT statement was detected. Debug PRINT outputs generate unnecessary network TDS packets, increase execution latency, and can cause buffer issues in client drivers.",
						"Remove debug PRINT statements before deploying to production. Use structured database logging or audit tables if diagnostics are required."),
				new FullLineCommentRule(), new CommentedOutSqlRule(),
				new TsqlLexicalSyntaxRule(),
				new TsqlControlFlowSyntaxRule(),
				new TsqlDmlSyntaxRule(),
				new TsqlDdlSyntaxRule(),
				new TsqlProgrammabilitySyntaxRule(),
				new TsqlAdvancedSyntaxRule(),
				new TsqlFunctionInvocationRule());
	}

	private static PatternSqlRule pattern(RuleDescriptor descriptor, String expression, PatternSqlRule.Source source,
			int anchorGroup, String message, String recommendation) {
		return new PatternSqlRule(descriptor, Pattern.compile(expression), source, anchorGroup, message,
				recommendation);
	}

	private static RuleDescriptor descriptor(String id, String title, Severity severity, IssueType type,
			String description) {
		return new RuleDescriptor(id, title, severity, type, description);
	}
}
