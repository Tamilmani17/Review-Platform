package com.newgen.tsqlanalyzer.rules;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.model.AnalysisResult;

class MissingNoLockRuleTest {

	private final SqlAnalyzerEngine engine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());

	@Test
	void skipsTempTables() {

		String sql = "SELECT Id FROM #Staging WHERE Id = @id;";

		AnalysisResult result = engine.analyze("temp.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsTableVariables() {

		String sql = "DECLARE @Items TABLE (Id INT);\n" + "INSERT INTO @Items (Id) VALUES (1);\n"
				+ "SELECT Id FROM @Items;";

		AnalysisResult result = engine.analyze("table-var.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsSystemViews() {

		String sql = "SELECT name FROM sys.objects WHERE type = 'U';";

		AnalysisResult result = engine.analyze("sys.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void acceptsReadUncommittedHint() {

		String sql = "SELECT Id FROM dbo.Customer WITH (READUNCOMMITTED) WHERE Id = @id;";

		AnalysisResult result = engine.analyze("read-uncommitted.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsFetchNextFromCursor() {

		String sql = "DECLARE c CURSOR FOR SELECT Id FROM dbo.Customer WITH (NOLOCK);\n" + "OPEN c;\n"
				+ "FETCH NEXT FROM c INTO @id;";

		AnalysisResult result = engine.analyze("cursor.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsCommonTableExpressions() {

		String sql = "WITH CTE AS (\n"
				+ "    SELECT b.PADDED_CIC_NO, A.MERCHANT_NUMBER\n"
				+ "    FROM NG_BBF_MERCHANT_DETAILS_GRID A WITH(NOLOCK)\n"
				+ "    INNER JOIN NG_BBF_EXTTABLE B WITH(NOLOCK) ON A.WI_NAME = B.WI_NAME\n"
				+ ")\n"
				+ "SELECT PADDED_CIC_NO, MERCHANT_NUMBER FROM CTE WHERE MERCHANT_NUMBER = '123';";

		AnalysisResult result = engine.analyze("cte.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsUserCteQueryReported() {

		String sql = "WITH CTE AS (SELECT b.PADDED_CIC_NO,c.CR_NUMBER,c.UNN_NO,C.NAME_OF_ENITITY_ENG,D.DISBURSAL_AMOUNT AS AMOUNT,D.TENURE,A.MERCHANT_NUMBER,TRY_CONVERT(DATE, F.INSTALMENT_DATE,105) AS INSTALLMENT_DATE,ROW_NUMBER() OVER (PARTITION BY A.MERCHANT_NUMBER ORDER BY TRY_CONVERT(DATE, F.INSTALMENT_DATE,105) DESC ) AS RN FROM NG_BBF_MERCHANT_DETAILS_GRID A WITH(NOLOCK) INNER JOIN NG_BBF_EXTTABLE B WITH(NOLOCK) ON A.WI_NAME = B.WI_NAME INNER JOIN NG_BBF_COMPANY_DATA C WITH (NOLOCK) ON A.WI_NAME = C.WI_NAME INNER JOIN NG_BBF_CHILD_INVOICE_DETAILS D WITH(NOLOCK) ON A.WI_NAME = D.WI_NAME and A.WI_NAME = D.WI_NAME INNER JOIN NG_BBF_CHILD_COMMODITY_DETAILS E WITH (NOLOCK) ON D.WI_NAME = E.WI_NAME AND D.WORKITEM_ID = E.WORKITEM_ID INNER JOIN NG_BBF_DISBURSAL_DATA_INSTALMENT_DETAILS_GRID_LOAD F WITH(NOLOCK) ON D.WI_NAME = F.WI_NAME AND D.WORKITEM_ID = F.WORKITEM_ID INNER JOIN NG_BBF_CHILD_SELL_COMMODITY_DETAILS G WITH(NOLOCK) ON G.WI_NAME = E.WI_NAME AND G.WORKITEM_ID = E.WORKITEM_ID LEFT JOIN NG_BBF_DISB_TRANCHES_STATUS H WITH(NOLOCK) ON H.WI_NAME = G.WI_NAME AND H.LAN_NUM = G.STIPULATION_ARRANGEMENT_REF_NUM WHERE A.WI_NAME =? AND E.TRANSACTION_REF_NUM <> '' AND E.TRANSACTION_REF_NUM IS NOT NULL AND (H.CURR_STATUS IS NULL OR H.CURR_STATUS NOT IN ('CLOSE','PENDING.CLOSURE','closed'))) SELECT PADDED_CIC_NO,CR_NUMBER, UNN_NO,NAME_OF_ENITITY_ENG, AMOUNT,TENURE,MERCHANT_NUMBER, INSTALLMENT_DATE FROM CTE WHERE RN = 1  ORDER BY CAST(INSTALLMENT_DATE AS DATE) DESC";

		AnalysisResult result = engine.analyze("user_cte.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsTableValuedFunctions() {

		String sql = "SELECT value FROM STRING_SPLIT('1,2,3', ',')\n"
				+ "CROSS APPLY dbo.fn_GetDetails(value) d;";

		AnalysisResult result = engine.analyze("tvf.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsDeleteStatements() {

		String sql = "DELETE FROM NG_POS_PQLIST_STATUS_GRID WHERE PQ_DESCRIPTION IN ('Narrative for Owner','Public Notice for Owner') AND wi_name = @WI_NAME;";

		AnalysisResult result = engine.analyze("delete.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsDeleteTopStatements() {

		String sql = "DELETE TOP (100) PERCENT FROM dbo.AuditLog WHERE CreatedDate < DATEADD(day, -30, GETDATE());";

		AnalysisResult result = engine.analyze("delete_top.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsDeleteTargetTableWithJoin() {

		String sql = "DELETE a FROM NG_TABLE_A a INNER JOIN NG_TABLE_B b WITH (NOLOCK) ON a.ID = b.ID WHERE b.Status = 'OLD';";

		AnalysisResult result = engine.analyze("delete_join.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsUpdateTargetTable() {

		String sql = "UPDATE o SET o.Status = 'CANCELLED' FROM dbo.Orders o INNER JOIN dbo.Customers c WITH (NOLOCK) ON o.CustomerId = c.CustomerId;";

		AnalysisResult result = engine.analyze("update_join.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void skipsPriorAndFirstFetchStatements() {

		String sql = "FETCH PRIOR FROM c INTO @id;\n" + "FETCH FIRST FROM c INTO @id;";

		AnalysisResult result = engine.analyze("fetch_prior.sql", sql);

		assertThat(result.getIssues()).noneMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}

	@Test
	void detectsMissingNoLockInDeleteSubquery() {

		String sql = "DELETE FROM dbo.Orders WHERE CustomerId IN (SELECT CustomerId FROM dbo.Customers WHERE Status = 'INACTIVE');";

		AnalysisResult result = engine.analyze("delete_subquery.sql", sql);

		assertThat(result.getIssues()).anyMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()) && issue.getSnippet().contains("dbo.Customers"));
	}

	@Test
	void detectsMissingNoLockInSelect() {

		String sql = "SELECT Id, Name FROM dbo.Customer WHERE Id = @id;";

		AnalysisResult result = engine.analyze("select_missing.sql", sql);

		assertThat(result.getIssues()).anyMatch(issue -> "TSA-REL-002".equals(issue.getRuleId()));
	}
}
