package com.newgen.propertyanalyzer.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.newgen.propertyanalyzer.model.PropertyAnalysisRequest;
import com.newgen.propertyanalyzer.model.PropertyAnalysisResult;
import com.newgen.propertyanalyzer.service.PropertyQueryAnalyzerService;

@RestController
@RequestMapping("/api/v1/properties")
public class PropertyAnalysisController {

	private final PropertyQueryAnalyzerService analyzerService;

	public PropertyAnalysisController(PropertyQueryAnalyzerService analyzerService) {
		this.analyzerService = analyzerService;
	}

	@PostMapping(path = "/analysis", consumes = MediaType.APPLICATION_JSON_VALUE)
	public PropertyAnalysisResult analyzeText(@Valid @RequestBody PropertyAnalysisRequest request) {
		return analyzerService.analyze(request.getFileName(), request.getContent(), request.getHtmlFileName(), request.getHtmlContent());
	}

	@PostMapping(path = "/analysis/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public PropertyAnalysisResult analyzeFile(
			@RequestPart("file") MultipartFile file,
			@RequestPart(value = "htmlFile", required = false) MultipartFile htmlFile) throws IOException {
		if (file.isEmpty()) {
			throw new IllegalArgumentException("Uploaded properties file must not be empty");
		}
		String content = new String(file.getBytes(), StandardCharsets.UTF_8);
		String htmlFileName = null;
		String htmlContent = null;
		if (htmlFile != null && !htmlFile.isEmpty()) {
			htmlFileName = htmlFile.getOriginalFilename();
			htmlContent = new String(htmlFile.getBytes(), StandardCharsets.UTF_8);
		}
		return analyzerService.analyze(file.getOriginalFilename(), content, htmlFileName, htmlContent);
	}
}
