package com.newgen.propertyanalyzer.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.newgen.propertyanalyzer.service.PropertyQueryAnalyzerService;
import com.newgen.tsqlanalyzer.api.ApiExceptionHandler;
import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;

class PropertyAnalysisControllerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		SqlAnalyzerEngine sqlEngine = new SqlAnalyzerEngine(QualityGatePolicy.defaults());
		PropertyQueryAnalyzerService service = new PropertyQueryAnalyzerService(sqlEngine);
		mockMvc = MockMvcBuilders.standaloneSetup(new PropertyAnalysisController(service))
				.setControllerAdvice(new ApiExceptionHandler()).build();
	}

	@Test
	void analyzesPropertiesJsonPayloadSuccessfully() throws Exception {
		String properties = "app.name=TestApp\\nuser.query=SELECT Id FROM dbo.Users WITH (NOLOCK)\\n";
		String requestBody = "{\"fileName\":\"app.properties\",\"content\":\"" + properties + "\"}";

		mockMvc.perform(post("/api/v1/properties/analysis")
				.contentType(MediaType.APPLICATION_JSON)
				.content(requestBody))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fileName").value("app.properties"))
				.andExpect(jsonPath("$.totalPropertiesCount").value(2))
				.andExpect(jsonPath("$.sqlPropertiesCount").value(1))
				.andExpect(jsonPath("$.nonSqlPropertiesCount").value(1));
	}

	@Test
	void analyzesUploadedPropertiesFileSuccessfully() throws Exception {
		String fileContent = "db.query = SELECT * FROM dbo.Customer WITH (NOLOCK)\n";
		MockMultipartFile file = new MockMultipartFile(
				"file", "queries.properties", "text/plain", fileContent.getBytes());

		mockMvc.perform(multipart("/api/v1/properties/analysis/file").file(file))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fileName").value("queries.properties"))
				.andExpect(jsonPath("$.sqlPropertiesCount").value(1));
	}

	@Test
	void rejectsEmptyPropertiesPayload() throws Exception {
		String requestBody = "{\"fileName\":\"empty.properties\",\"content\":\"   \"}";

		mockMvc.perform(post("/api/v1/properties/analysis")
				.contentType(MediaType.APPLICATION_JSON)
				.content(requestBody))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Properties content must not be blank"));
	}
}
