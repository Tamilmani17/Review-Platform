package com.newgen.propertyanalyzer.template;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TemplateConfigValidatorTest {

	private final TemplateConfigValidator validator = new TemplateConfigValidator();

	private static final String VALID_USER_PROPERTY_FILE =
			"[TemplateDetails]\n"
			+ "DOCUMENTNAME=Dossier Repayment schedule ARB\n"
			+ "TEMPLATE_NAME=Dossier Repayment schedule ARB\n"
			+ "VIEWER=html\n"
			+ "CONTAINS_GRIDS=TRUE\n"
			+ "VOLUMEID=3\n"
			+ "RUN_PROC=FALSE\n"
			+ "\n"
			+ "[TableNames]\n"
			+ "TABLE_NAMES=date,Application_data,header_data,amortization_grid_data,fee_charg_grid_data,fee_charg_grid_data1,compnay_details,watermark,fee_charg_grid_data2,Entity_Name\n"
			+ "\n"
			+ "[Grids]\n"
			+ "GridNames=grid_Amortization_grid,grid_Authorised_signatory_grids\n"
			+ "\n"
			+ "[watermark]\n"
			+ "TEMP_DB_COL_MAPPING=chk_flagwatermark=watermarkflag#chk_logowidth=logowidth#wsname=curr_wsname\n"
			+ "querry=select iif(curr_wsname in ('PQ1 without SIMAH','PQ2 with SIMAH','Sales Rework'),'block','none') as \"watermarkflag\",iif(curr_wsname in ('PQ1 without SIMAH','PQ2 with SIMAH','Sales Rework'),'680px','450px') as \"logowidth\", curr_wsname from NG_POS_EXTTABLE where WI_NAME='$$winame$$'\n"
			+ "\n"
			+ "[date]\n"
			+ "TEMP_DB_COL_MAPPING=generation_date=date\n"
			+ "querry=SELECT convert(VARCHAR, getdate(), 104) AS date\n"
			+ "\n"
			+ "[header_data]\n"
			+ "TEMP_DB_COL_MAPPING=user_name=RM_NAME#branchNum=BRANCH\n"
			+ "querry=select (select CONCAT(personalname,' ',FamilyName) from pdbuser where UserName= RM_NAME) as RM_NAME,(select city_ar from ng_mast_city where city like '%'+ (NG_POS_EXTTABLE.BRANCH) +'%') as BRANCH FROM NG_POS_EXTTABLE where wi_name='$$winame$$'\n"
			+ "\n"
			+ "[compnay_details]\n"
			+ "TEMP_DB_COL_MAPPING=user_city=CITY#winame=wi_name#entity_name=name_of_entity_arb#cic=cic\n"
			+ "querry=select substring(CITY,CHARINDEX('-',CITY)+1,len(CITY)) CITY,wi_name,name_of_entity_arb,cic from NG_POS_COMPANY_DATA where wi_name='$$winame$$'\n"
			+ "\n"
			+ "[Entity_Name]\n"
			+ "TEMP_DB_COL_MAPPING=company_name=name_of_entity_arb\n"
			+ "querry=SELECT TOP 1 CASE  WHEN b.COMPANY_NAME_AR IS NOT NULL AND LTRIM(RTRIM(b.COMPANY_NAME_AR)) <> '' THEN b.COMPANY_NAME_AR ELSE a.NAME_OF_ENTITY_ARB END AS NAME_OF_ENTITY_ARB FROM NG_POS_COMPANY_DATA a WITH(NOLOCK) left join  NG_POS_THIQAH_DETAILS b WITH(NOLOCK)ON B.WI_NAME = A.WI_NAME WHERE A.WI_NAME ='$$winame$$'\n"
			+ "\n"
			+ "[Application_data]\n"
			+ "TEMP_DB_COL_MAPPING=DISBBURSAL_ACC_NO_NON_FORMATTED= DISBBURSAL_ACC_NO#product_type=PRODUCT_CATEGORY#frequency=FREQUENCY#request_amt=REQ_AMNT_SAR#tanure=TENURE#contract_date=CONTRACT_DATE#porposed_rate=PROPOSED_PROFIT#APR=APR#IRR=EFFECTIVE_RATE#Installment_amt=INSTALLMENT_AMNT#total_pf=TOTAL_PROFIT#TOTAL_AMOUNT=TOTALAMOUNT#Big_amt=BIG_AMT\n"
			+ "querry=select DISBBURSAL_ACC_NO, (SELECT  PRODUCT_CATEGORY_AR FROM NG_MAST_PRODUCT WHERE PRODUCT_CATEGORY = PRODUCT_CATEGORY)  AS PRODUCT_CATEGORY,( SELECT FREQUENCY_AR FROM NG_MAST_FREQUENCY WHERE FREQUENCY=(select FREQUENCY from NG_POS_APPLICATION_DATA where wi_name='$$winame$$')) AS FREQUENCY,format(cast(REQ_AMNT_SAR as float),'N') as REQ_AMNT_SAR,TENURE,format(cast(CONTRACT_DATE as date),'yyyy/MM/dd','en') as CONTRACT_DATE,format(cast(PROPOSED_PROFIT as float),'N') as PROPOSED_PROFIT, format(cast(APR as float),'N') as APR,format(cast(INSTALLMENT_AMNT as float),'N') as INSTALLMENT_AMNT,format(cast(TOTAL_PROFIT as float),'N') as TOTAL_PROFIT,format((CAST(REQ_AMNT_SAR AS float))+ CAST(TOTAL_PROFIT AS float),'N') AS TOTALAMOUNT,format(cast(EFFECTIVE_RATE as float),'N') as EFFECTIVE_RATE,format(CAST(REQ_AMNT_SAR AS float)+ CAST(TOTAL_PROFIT AS float)+(select TOTAL_FEES from NG_POS_FEES_CHRGD_GRID where wi_name ='$$winame$$' and fees_name='Admin Fees' ),'N') as BIG_AMT from NG_POS_APPLICATION_DATA where wi_name='$$winame$$'\n"
			+ "\n"
			+ "[amortization_grid_data]\n"
			+ "TEMP_DB_COL_MAPPING=first_repy_dt=INSTALMENT_DATE#First_inst_amt=INSTALLMENT_AMNT\n"
			+ "querry=select top 1 convert(date,INSTALMENT_DATE,103)INSTALMENT_DATE,format(cast(INSTALMENT_AMOUNT as float),'N') as INSTALLMENT_AMNT from NG_POS_INSTALMENT_DETAILS_GRID where wi_name='$$winame$$' ORDER BY cast(INSTALMENT_NO as numeric) asc\n"
			+ "\n"
			+ "[fee_charg_grid_data]\n"
			+ "TEMP_DB_COL_MAPPING=fees_per=FEES_PER#total_fee_AMT=TOTAL_FEES\n"
			+ "querry=select format(cast(FEES_PER as float),'N') as FEES_PER,format(cast(fees_amnt as float),'N') as TOTAL_FEES from NG_POS_FEES_CHRGD_GRID where wi_name='$$winame$$' and fees_name='Admin Fees'\n"
			+ "\n"
			+ "[fee_charg_grid_data1]\n"
			+ "TEMP_DB_COL_MAPPING=fees_peer1=FEES_PER#total_fee_AMTT1=TOTAL_FEES\n"
			+ "querry=select format(cast(FEES_PER as float),'N') as FEES_PER,format(cast(fees_amnt as float),'N') as TOTAL_FEES from NG_POS_FEES_CHRGD_GRID where wi_name='$$winame$$' and fees_name='Broker Fees'\n"
			+ "\n"
			+ "[fee_charg_grid_data2]\n"
			+ "TEMP_DB_COL_MAPPING=total_fee_AMT2=TOTAL_FEES\n"
			+ "querry=select format(cast(TOTAL_FEES as float),'N') as TOTAL_FEES from NG_POS_FEES_CHRGD_GRID where wi_name='$$winame$$' and fees_name='Admin fees'\n"
			+ "\n"
			+ "[grid_Amortization_grid]\n"
			+ "col_lbl=INSTALMENT_NO,INSTALMENT_DATE,INSTALLMENT_DATE_HIJRI,INSTALMENT_AMOUNT,PRINCIPAL,PROFIT,OUTSTANDING_BALANCE\n"
			+ "querry=select INSTALMENT_NO,INSTALMENT_DATE,INSTALLMENT_DATE_HIJRI,format(cast(INSTALMENT_AMOUNT as float),'N')INSTALMENT_AMOUNT,format(cast(PRINCIPAL as float),'N')PRINCIPAL,format(cast(PROFIT as float),'N')PROFIT ,format(cast(OUTSTANDING_BALANCE as float),'N')OUTSTANDING_BALANCE from NG_POS_INSTALMENT_DETAILS_GRID where wi_name='$$winame$$' ORDER BY cast(INSTALMENT_NO as numeric) asc\n"
			+ "\n"
			+ "[grid_Authorised_signatory_grids]\n"
			+ "col_lbl=SIGNATORY_NAME,ID_NUMBER,Sign\n"
			+ "querry=select trim(FirstNameAR+' '+SecondNameAR+' '+FamilyNameAR) as SIGNATORY_NAME ,ID_NUMBER,'<br><br>...............................' as sign from NG_POS_RELATED_PARTY_ROLES_GRID where wi_name='$$winame$$' and PARTY_TYPE='Individual' and AUTHORIZED_SIGNATORY = 'TRUE' AND PARENT_CR=(SELECT  CR_NUMBER FROM NG_POS_COMPANY_DATA WHERE wi_name like '$$winame$$')\n";

	@Test
	void validatesCompleteUserTemplatePropertyFileSuccessfully() {
		TemplateValidationResult result = validator.validate(VALID_USER_PROPERTY_FILE);

		assertThat(result.isTemplateConfig()).isTrue();
		assertThat(result.isAllRulesSatisfied()).isTrue();
		assertThat(result.getFailedMappingsCount()).isZero();
		assertThat(result.getTotalMappingsCount()).isGreaterThan(20);
		assertThat(result.getRules()).hasSizeGreaterThanOrEqualTo(5);
		assertThat(result.getRules()).allMatch(r -> r.getStatus() != RuleCheck.Status.FAILED);
	}

	@Test
	void detectsMissingGridsSectionWhenContainsGridsIsTrue() {
		String invalid = "[TemplateDetails]\nCONTAINS_GRIDS=TRUE\n[TableNames]\nTABLE_NAMES=date\n[date]\nTEMP_DB_COL_MAPPING=d=date\nquerry=SELECT getdate() as date\n";
		TemplateValidationResult result = validator.validate(invalid);

		assertThat(result.isTemplateConfig()).isTrue();
		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 1 && r.getStatus() == RuleCheck.Status.FAILED);
	}

	@Test
	void detectsMissingGridSectionDeclaredInGridNames() {
		String invalid = "[TemplateDetails]\nCONTAINS_GRIDS=TRUE\n[Grids]\nGridNames=grid_Amortization,grid_Missing\n"
				+ "[grid_Amortization]\ncol_lbl=ID\nquerry=SELECT 1 AS ID\n";
		TemplateValidationResult result = validator.validate(invalid);

		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 2 && r.getStatus() == RuleCheck.Status.FAILED);
	}

	@Test
	void detectsMissingColumnInGridColLbl() {
		String invalid = "[TemplateDetails]\nCONTAINS_GRIDS=TRUE\n[Grids]\nGridNames=grid_A\n"
				+ "[grid_A]\ncol_lbl=ID,AMOUNT,MISSING_COL\nquerry=SELECT 1 AS ID, 100 AS AMOUNT\n";
		TemplateValidationResult result = validator.validate(invalid);

		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getFailedMappingsCount()).isEqualTo(1);
		assertThat(result.getColumnMappings()).anyMatch(c -> "MISSING_COL".equals(c.getTempColName()) && !c.isMatched());
	}

	@Test
	void detectsMissingTableSectionDeclaredInTableNames() {
		String invalid = "[TableNames]\nTABLE_NAMES=table1,table2_missing\n[table1]\nTEMP_DB_COL_MAPPING=a=colA\nquerry=SELECT 1 AS colA\n";
		TemplateValidationResult result = validator.validate(invalid);

		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 4 && r.getStatus() == RuleCheck.Status.FAILED);
	}

	@Test
	void detectsMissingColumnInTableTempDbColMapping() {
		String invalid = "[TableNames]\nTABLE_NAMES=table1\n[table1]\nTEMP_DB_COL_MAPPING=a=colA#b=MISSING_DB_COL\nquerry=SELECT 1 AS colA\n";
		TemplateValidationResult result = validator.validate(invalid);

		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getFailedMappingsCount()).isEqualTo(1);
		assertThat(result.getColumnMappings()).anyMatch(c -> "MISSING_DB_COL".equals(c.getDbColName()) && !c.isMatched());
	}

	@Test
	void detectsUnmappedQueryColumnMissingInColLbl() {
		String template = "[TemplateDetails]\nCONTAINS_GRIDS=TRUE\n[Grids]\nGridNames=grid_Authorised_signatory_grids\n"
				+ "[grid_Authorised_signatory_grids]\n"
				+ "col_lbl=ID_NUMBER,Sign\n"
				+ "querry=select trim(FirstNameAR+' '+SecondNameAR+' '+FamilyNameAR) as SIGNATORY_NAME ,ID_NUMBER,'<br><br>...............................' as sign from NG_POS_RELATED_PARTY_ROLES_GRID where wi_name='$$winame$$'\n";

		TemplateValidationResult result = validator.validate(template);

		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 3 && r.getStatus() == RuleCheck.Status.FAILED);
		assertThat(result.getColumnMappings()).anyMatch(c -> "SIGNATORY_NAME".equals(c.getDbColName()) && !c.isMatched());
	}

	@Test
	void validatesMatchingHtmlAndPropertyFileSuccessfully() {
		String html = "<!DOCTYPE html><html><body>\n"
				+ "<div>Generation Date: ##generation_date##</div>\n"
				+ "<div>Company: ##company_name##</div>\n"
				+ "<div>RM: ##user_name## Branch: ##branchNum##</div>\n"
				+ "<div>Watermark: ##chk_flagwatermark## Logo: ##chk_logowidth## WS: ##wsname##</div>\n"
				+ "<div>City: ##user_city## WI: ##winame## Entity: ##entity_name## CIC: ##cic##</div>\n"
				+ "<div>Disbursal: ##DISBBURSAL_ACC_NO_NON_FORMATTED## Prod: ##product_type## Freq: ##frequency## Req: ##request_amt## Tenure: ##tanure## Contract: ##contract_date## Rate: ##porposed_rate## APR: ##APR## IRR: ##IRR## Inst: ##Installment_amt## Profit: ##total_pf## Total: ##TOTAL_AMOUNT## Big: ##Big_amt##</div>\n"
				+ "<div>First Repay: ##first_repy_dt## First Inst: ##First_inst_amt##</div>\n"
				+ "<div>Fee Per: ##fees_per## Total Fee: ##total_fee_AMT##</div>\n"
				+ "<div>Fee Per 1: ##fees_peer1## Total Fee 1: ##total_fee_AMTT1##</div>\n"
				+ "<div>Total Fee 2: ##total_fee_AMT2##</div>\n"
				+ "<table id=\"grid_Amortization_grid\"></table>\n"
				+ "<table id=\"grid_Authorised_signatory_grids\"></table>\n"
				+ "</body></html>";

		TemplateValidationResult result = validator.validate(VALID_USER_PROPERTY_FILE, "Dossier.html", html);

		assertThat(result.isTemplateConfig()).isTrue();
		assertThat(result.isAllRulesSatisfied()).isTrue();
		assertThat(result.getHtmlCrossCheck().isHtmlProvided()).isTrue();
		assertThat(result.getHtmlCrossCheck().isAllCrossChecksPassed()).isTrue();
		assertThat(result.getHtmlCrossCheck().getMissingInHtmlCount()).isZero();
		assertThat(result.getHtmlCrossCheck().getUnmappedInPropertyCount()).isZero();
		assertThat(result.getHtmlCrossCheck().getMatchedCount()).isGreaterThan(20);
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 7 && r.getStatus() == RuleCheck.Status.PASSED);
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 8 && r.getStatus() == RuleCheck.Status.PASSED);
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 9 && r.getStatus() == RuleCheck.Status.PASSED);
	}

	@Test
	void detectsMissingPlaceholdersAndGridsInHtml() {
		String incompleteHtml = "<html><body><div>##company_name##</div></body></html>";

		TemplateValidationResult result = validator.validate(VALID_USER_PROPERTY_FILE, "Dossier.html", incompleteHtml);

		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getHtmlCrossCheck().isAllCrossChecksPassed()).isFalse();
		assertThat(result.getHtmlCrossCheck().getMissingInHtmlCount()).isGreaterThan(0);
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 7 && r.getStatus() == RuleCheck.Status.FAILED);
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 8 && r.getStatus() == RuleCheck.Status.FAILED);
	}

	@Test
	void detectsExtraUnmappedTagsInHtml() {
		String htmlWithExtraTag = "<!DOCTYPE html><html><body>\n"
				+ "<div>Generation Date: ##generation_date##</div>\n"
				+ "<div>Company: ##company_name##</div>\n"
				+ "<div>RM: ##user_name## Branch: ##branchNum##</div>\n"
				+ "<div>Watermark: ##chk_flagwatermark## Logo: ##chk_logowidth## WS: ##wsname##</div>\n"
				+ "<div>City: ##user_city## WI: ##winame## Entity: ##entity_name## CIC: ##cic##</div>\n"
				+ "<div>Disbursal: ##DISBBURSAL_ACC_NO_NON_FORMATTED## Prod: ##product_type## Freq: ##frequency## Req: ##request_amt## Tenure: ##tanure## Contract: ##contract_date## Rate: ##porposed_rate## APR: ##APR## IRR: ##IRR## Inst: ##Installment_amt## Profit: ##total_pf## Total: ##TOTAL_AMOUNT## Big: ##Big_amt##</div>\n"
				+ "<div>First Repay: ##first_repy_dt## First Inst: ##First_inst_amt##</div>\n"
				+ "<div>Fee Per: ##fees_per## Total Fee: ##total_fee_AMT##</div>\n"
				+ "<div>Fee Per 1: ##fees_peer1## Total Fee 1: ##total_fee_AMTT1##</div>\n"
				+ "<div>Total Fee 2: ##total_fee_AMT2##</div>\n"
				+ "<div>Extra Tag: ##unmapped_custom_arabic_text##</div>\n"
				+ "<table id=\"grid_Amortization_grid\"></table>\n"
				+ "<table id=\"grid_Authorised_signatory_grids\"></table>\n"
				+ "</body></html>";

		TemplateValidationResult result = validator.validate(VALID_USER_PROPERTY_FILE, "Dossier.html", htmlWithExtraTag);

		assertThat(result.isAllRulesSatisfied()).isFalse();
		assertThat(result.getHtmlCrossCheck().getUnmappedInPropertyCount()).isEqualTo(1);
		assertThat(result.getRules()).anyMatch(r -> r.getRuleNumber() == 9 && r.getStatus() == RuleCheck.Status.FAILED);
		assertThat(result.getHtmlCrossCheck().getItems()).anyMatch(i -> "##unmapped_custom_arabic_text##".equals(i.getHtmlPlaceholder()) && i.getStatus() == HtmlMappingItem.Status.UNMAPPED_IN_PROPERTY);
	}
}
