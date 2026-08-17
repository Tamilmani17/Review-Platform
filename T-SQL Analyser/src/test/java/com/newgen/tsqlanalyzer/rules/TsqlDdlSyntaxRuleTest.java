package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.IssueType;
import com.newgen.tsqlanalyzer.model.SqlIssue;

class TsqlDdlSyntaxRuleTest {

	private final TsqlDdlSyntaxRule rule = new TsqlDdlSyntaxRule();

	@Test
	void detectsCreateTableMissingName() {
		String sql = "CREATE TABLE (Id INT);";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing table name");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
	}

	@Test
	void detectsCreateTableEmptyColumns() {
		String sql = "CREATE TABLE dbo.Customer ();";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Empty column list");
	}

	@Test
	void detectsTrailingCommaInCreateTable() {
		String sql = "CREATE TABLE dbo.Customer (Id INT, Name VARCHAR(50), );";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Trailing comma in table definition");
	}

	@Test
	void detectsCreateIndexMissingTable() {
		String sql = "CREATE INDEX IX_Customer ON (Email);";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing table in CREATE INDEX");
	}

	@Test
	void detectsCreateViewMissingAs() {
		String sql = "CREATE VIEW dbo.vCustomer SELECT Id FROM dbo.Customer;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing AS keyword in VIEW definition");
	}

	@Test
	void detectsCreateViewOrderByWithoutTop() {
		String sql = "CREATE VIEW dbo.vCustomer AS SELECT Id, Name FROM dbo.Customer ORDER BY Name ASC;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("ORDER BY clause in VIEW without TOP or OFFSET");
	}

	@Test
	void detectsCreateTriggerMissingOn() {
		String sql = "CREATE TRIGGER trg_Audit AFTER INSERT AS BEGIN SELECT 1; END";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing ON clause in TRIGGER");
	}

	@Test
	void detectsAlterTableMissingAddKeyword() {
		String sql = "ALTER TABLE NG_POS_SIMAH_DELIQUENCIES_SUMMARY\n"
				+ "o_150_over_num AS\n"
				+ "    TRY_CONVERT(NUMERIC(18,2), REPLACE(o_150_over, ',', ''))\n"
				+ "    PERSISTED;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing 'ADD' keyword or invalid action in ALTER TABLE");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
		assertThat(issues.get(0).getMessage()).contains("o_150_over_num");
	}

	@Test
	void detectsAlterTableEmptyAddClause() {
		String sql = "ALTER TABLE dbo.Customer ADD;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing definition in ALTER TABLE ADD");
	}

	@Test
	void detectsAlterTableEmptyDropClause() {
		String sql = "ALTER TABLE dbo.Customer DROP;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing target in ALTER TABLE DROP");
	}

	@Test
	void detectsAlterTableAddComputedColumnMissingAsKeyword() {
		String sql = "ALTER TABLE NG_POS_SIMAH_DELIQUENCIES_SUMMARY\n"
				+ "add o_150_over_num \n"
				+ "    TRY_CONVER(NUMERIC(18,2), REPLACE(o_150_over, ',', ''))";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isNotEmpty();
		assertThat(issues.get(0).getTitle()).contains("Missing 'AS' keyword before computed column expression");
		assertThat(issues.get(0).getType()).isEqualTo(IssueType.SYNTAX_ERROR);
		assertThat(issues.get(0).getMessage()).contains("o_150_over_num");
	}

	@Test
	void validDdlPassesCleanly() {
		String sql = "CREATE TABLE dbo.Customer (\n"
				+ "    Id INT NOT NULL PRIMARY KEY,\n"
				+ "    Name VARCHAR(100) NOT NULL,\n"
				+ "    CreatedDate DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME()\n"
				+ ");\n"
				+ "CREATE UNIQUE NONCLUSTERED INDEX IX_Customer_Name ON dbo.Customer (Name ASC);\n"
				+ "CREATE VIEW dbo.vCustomer AS SELECT TOP 100 Id, Name FROM dbo.Customer ORDER BY Name ASC;\n"
				+ "CREATE TRIGGER trg_CustomerAudit ON dbo.Customer AFTER INSERT, UPDATE AS BEGIN SET NOCOUNT ON; END;\n"
				+ "ALTER TABLE NG_POS_SIMAH_DELIQUENCIES_SUMMARY ADD o_150_over_num AS TRY_CONVERT(NUMERIC(18,2), REPLACE(o_150_over, ',', '')) PERSISTED;\n"
				+ "ALTER TABLE NG_POS_SIMAH_DELIQUENCIES_SUMMARY add o_150_over_num AS TRY_CONVERT(NUMERIC(18,2), REPLACE(o_150_over, ',', ''));\n"
				+ "ALTER TABLE dbo.Customer ADD Active BIT NOT NULL DEFAULT 1;\n"
				+ "ALTER TABLE dbo.Customer ADD (ColA INT, ColB VARCHAR(50));\n"
				+ "ALTER TABLE dbo.Customer ALTER COLUMN Name VARCHAR(200) NOT NULL;\n"
				+ "ALTER TABLE dbo.Customer DROP COLUMN ColB;\n"
				+ "ALTER TABLE dbo.Customer CHECK CONSTRAINT ALL;\n"
				+ "ALTER TABLE dbo.Customer ENABLE TRIGGER ALL;";
		List<SqlIssue> issues = rule.inspect(new AnalysisContext(sql));

		assertThat(issues).isEmpty();
	}
}
