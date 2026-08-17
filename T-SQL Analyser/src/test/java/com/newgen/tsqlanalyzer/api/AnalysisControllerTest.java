package com.newgen.tsqlanalyzer.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.newgen.tsqlanalyzer.config.AnalyzerProperties;
import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.service.AnalysisService;

class AnalysisControllerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {

		AnalyzerProperties properties = new AnalyzerProperties();

		AnalysisService service = new AnalysisService(new SqlAnalyzerEngine(QualityGatePolicy.defaults()), properties);

		mockMvc = MockMvcBuilders.standaloneSetup(new AnalysisController(service))
				.setControllerAdvice(new ApiExceptionHandler()).build();
	}

	@Test
	void returnsStructuredAnalysis() throws Exception {

		String request = "{\"fileName\":\"demo.sql\",\"sql\":\"SELECT * FROM dbo.Customer;\"}";

		mockMvc.perform(post("/api/v1/analysis").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andExpect(jsonPath("$.fileName").value("demo.sql"))
				.andExpect(jsonPath("$.summary.totalIssues").value(2)).andExpect(jsonPath("$.issues[0].line").value(1));
	}

	@Test
	void rejectsBlankSql() throws Exception {

		mockMvc.perform(post("/api/v1/analysis").contentType(MediaType.APPLICATION_JSON)
				.content("{\"fileName\":\"empty.sql\",\"sql\":\" \"}")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("sql must not be blank"));
	}

	@Test
	void exposesRuleCatalog() throws Exception {

		mockMvc.perform(get("/api/v1/rules")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").isNotEmpty());
	}
}