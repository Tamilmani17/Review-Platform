package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class TsqlDmlSyntaxRuleTest {

	private final TsqlDmlSyntaxRule rule = new TsqlDmlSyntaxRule();

	@Test
	void detectsEmptySelectColumnList() {
		String sql = "SELECT FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Empty SELECT column list");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
	}

	@Test
	void detectsTrailingCommaInSelectList() {
		String sql = "SELECT Id, Name, FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).hasSize(1);
		assertThat(issues.get(0).getTitle()).contains("Trailing comma");
	}

	@Test
	void detectsMisplacedWhereBeforeFrom() {
		String sql = "SELECT Id WHERE Id = 1 FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Misplaced FROM clause");
	}

	@Test
	void detectsJoinMissingOnCondition() {
		String sql = "SELECT c.Id FROM dbo.Customer c INNER JOIN dbo.Orders o WHERE c.Id = 1;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing ON condition in JOIN");
	}

	@Test
	void detectsInsertMissingTargetTable() {
		String sql = "INSERT INTO VALUES (1, 2);";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing target table in INSERT");
	}

	@Test
	void detectsInsertColumnCountMismatch() {
		String sql = "INSERT INTO dbo.Customer (Id, Name, Email) VALUES (1, 'John');";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Column count and VALUES count mismatch");
	}

	@Test
	void detectsUpdateMissingSetClause() {
		String sql = "UPDATE dbo.Customer WHERE Id = 1;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing SET clause in UPDATE");
	}

	@Test
	void detectsDeleteMissingTargetTable() {
		String sql = "DELETE WHERE Id = 1;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing target table in DELETE");
	}

	@Test
	void detectsMergeMissingSemicolon() {
		String sql = "MERGE dbo.Target t USING dbo.Source s ON t.Id = s.Id WHEN MATCHED THEN UPDATE SET t.Val = s.Val";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("MERGE statement must terminate with a semicolon");
	}

	@Test
	void handlesSubqueryWithUnionAndVariableAssignmentWithoutFalsePositives() {
		String sql = "SELECT @CORTEX_TOT_THRGPUT_12MNTH = SUM(CORTEX_TOT_THRGPUT_12MNTH) \n"
				+ "FROM (\n"
				+ "    SELECT CAST(REPLACE(IIF(TOT_THRGPUT_12MNTH = '', '0', TOT_THRGPUT_12MNTH), ',', '') AS decimal(18,2)) AS CORTEX_TOT_THRGPUT_12MNTH \n"
				+ "    FROM NG_POS_STMTDATA_CORTEX_DETAIL WITH (NOLOCK) WHERE WI_NAME = @WI_NAME\n"
				+ "    UNION\n"
				+ "    SELECT CAST(REPLACE(IIF(TOT_THRGPUT_12MNTH = '', '0', TOT_THRGPUT_12MNTH), ',', '') AS decimal(18,2)) AS CORTEX_TOT_THRGPUT_12MNTH \n"
				+ "    FROM NG_POS_STMTDATA_OTHER_DETAIL WITH (NOLOCK) WHERE WI_NAME = @WI_NAME\n"
				+ ") a;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}

	@Test
	void insertIntoTableVariableAndPhysicalTableWithSelectPassesCleanly() {
		String sql = "INSERT INTO @MonthlyThroughput (MonthDate, Col1, Col2, TotalThru, OldCicThru, MonthIndex)\n"
				+ "SELECT MonthDate, Col1, Col2, TotalThru, OldCicThru, MonthIndex\n"
				+ "FROM NG_POS_MONTHLY_THROUGHPUT\n"
				+ "WHERE WI_NAME = @WI_NAME;\n"
				+ "INSERT INTO NG_POS_PQLIST_STATUS_GRID (Col1, Col2, Col3)\n"
				+ "SELECT a, b, c FROM #temp;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}

	@Test
	void validDmlPassesCleanly() {
		String sql = "SELECT c.Id, c.Name FROM dbo.Customer c INNER JOIN dbo.Orders o ON c.Id = o.CustomerId WHERE c.Active = 1 GROUP BY c.Id, c.Name HAVING COUNT(o.Id) > 5 ORDER BY c.Name ASC;\n"
				+ "INSERT INTO dbo.Customer (Id, Name) VALUES (1, 'Alice');\n"
				+ "UPDATE dbo.Customer SET Active = 1 WHERE Id = 1;\n"
				+ "DELETE FROM dbo.Customer WHERE Inactive = 1;\n"
				+ "MERGE dbo.Target t USING dbo.Source s ON t.Id = s.Id WHEN MATCHED THEN UPDATE SET t.Val = s.Val;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}
}
