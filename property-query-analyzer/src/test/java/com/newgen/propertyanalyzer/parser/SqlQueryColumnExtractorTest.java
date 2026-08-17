package com.newgen.propertyanalyzer.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

class SqlQueryColumnExtractorTest {

	private final SqlQueryColumnExtractor extractor = new SqlQueryColumnExtractor();

	@Test
	void extractsSimpleAndAliasedColumns() {
		String sql = "SELECT INSTALMENT_NO, INSTALMENT_DATE, format(cast(INSTALMENT_AMOUNT as float),'N') as INSTALMENT_AMOUNT FROM dbo.Table";
		Set<String> cols = extractor.extractOutputColumns(sql);

		assertThat(cols).contains("INSTALMENT_NO", "INSTALMENT_DATE", "INSTALMENT_AMOUNT");
	}

	@Test
	void extractsColumnsWithTrailingAliasWithoutAs() {
		String sql = "select substring(CITY,CHARINDEX('-',CITY)+1,len(CITY)) CITY,wi_name,name_of_entity_arb,cic from NG_POS_COMPANY_DATA";
		Set<String> cols = extractor.extractOutputColumns(sql);

		assertThat(cols).contains("CITY", "WI_NAME", "NAME_OF_ENTITY_ARB", "CIC");
	}

	@Test
	void extractsColumnsWithQuotesAndSubqueries() {
		String sql = "select iif(curr_wsname in ('PQ1','PQ2'),'block','none') as \"watermarkflag\", iif(...) as \"logowidth\", curr_wsname from NG_POS_EXTTABLE";
		Set<String> cols = extractor.extractOutputColumns(sql);

		assertThat(cols).contains("WATERMARKFLAG", "LOGOWIDTH", "CURR_WSNAME");
	}

	@Test
	void extractsCaseStatementAliases() {
		String sql = "SELECT TOP 1 CASE WHEN b.COMPANY_NAME_AR IS NOT NULL THEN b.COMPANY_NAME_AR ELSE a.NAME_OF_ENTITY_ARB END AS NAME_OF_ENTITY_ARB FROM NG_POS_COMPANY_DATA a";
		Set<String> cols = extractor.extractOutputColumns(sql);

		assertThat(cols).contains("NAME_OF_ENTITY_ARB");
	}

	@Test
	void extractsComplexApplicationDataColumns() {
		String sql = "select DISBBURSAL_ACC_NO, (SELECT PRODUCT_CATEGORY_AR FROM NG_MAST_PRODUCT) AS PRODUCT_CATEGORY,"
				+ "( SELECT FREQUENCY_AR FROM NG_MAST_FREQUENCY) AS FREQUENCY,format(cast(REQ_AMNT_SAR as float),'N') as REQ_AMNT_SAR,"
				+ "TENURE,format(cast(CONTRACT_DATE as date),'yyyy/MM/dd','en') as CONTRACT_DATE,"
				+ "format(cast(PROPOSED_PROFIT as float),'N') as PROPOSED_PROFIT, format(cast(APR as float),'N') as APR,"
				+ "format(cast(INSTALLMENT_AMNT as float),'N') as INSTALLMENT_AMNT,format(cast(TOTAL_PROFIT as float),'N') as TOTAL_PROFIT,"
				+ "format((CAST(REQ_AMNT_SAR AS float))+ CAST(TOTAL_PROFIT AS float),'N') AS TOTALAMOUNT,"
				+ "format(cast(EFFECTIVE_RATE as float),'N') as EFFECTIVE_RATE,"
				+ "format(CAST(REQ_AMNT_SAR AS float)+ CAST(TOTAL_PROFIT AS float)+(select TOTAL_FEES from NG_POS_FEES_CHRGD_GRID ),'N') as BIG_AMT "
				+ "from NG_POS_APPLICATION_DATA";

		Set<String> cols = extractor.extractOutputColumns(sql);

		assertThat(cols).contains(
				"DISBBURSAL_ACC_NO", "PRODUCT_CATEGORY", "FREQUENCY", "REQ_AMNT_SAR",
				"TENURE", "CONTRACT_DATE", "PROPOSED_PROFIT", "APR",
				"INSTALLMENT_AMNT", "TOTAL_PROFIT", "TOTALAMOUNT", "EFFECTIVE_RATE", "BIG_AMT"
		);
	}
}
