package com.newgen.reviewplatform.portal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = ReviewPortalApplication.class)
@AutoConfigureMockMvc
class ReviewPortalApplicationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoadsAndMountsTsqlRulesEndpoint() throws Exception {
		mockMvc.perform(get("/api/v1/rules"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").isNotEmpty());
	}

	@Test
	void mountsPropertiesAnalysisEndpoint() throws Exception {
		String properties = "customer.query = SELECT Id FROM dbo.Customer WITH (NOLOCK)\\n";
		String payload = "{\"fileName\":\"app.properties\",\"content\":\"" + properties + "\"}";

		mockMvc.perform(post("/api/v1/properties/analysis")
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fileName").value("app.properties"))
				.andExpect(jsonPath("$.sqlPropertiesCount").value(1));
	}
}
