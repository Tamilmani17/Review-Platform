package com.newgen.tsqlanalyzer.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.newgen.tsqlanalyzer.model.AnalysisResult;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.service.AnalysisService;

@RestController
@RequestMapping("/api/v1")
public class AnalysisController {

	private final AnalysisService analysisService;

	public AnalysisController(AnalysisService analysisService) {
		this.analysisService = analysisService;
	}

	@PostMapping(path = "/analysis", consumes = MediaType.APPLICATION_JSON_VALUE)
	public AnalysisResult analyzeText(@Valid @RequestBody AnalyzeSqlRequest request) {
		return analysisService.analyze(request.getFileName(), request.getSql());
	}

	@PostMapping(path = "/analysis/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public AnalysisResult analyzeFile(@RequestPart("file") MultipartFile file) throws IOException {
		if (file.isEmpty()) {
			throw new IllegalArgumentException("Uploaded SQL file must not be empty");
		}
		return analysisService.analyze(file.getOriginalFilename(), new String(file.getBytes(), StandardCharsets.UTF_8));
	}

	@GetMapping("/rules")
	public List<RuleDescriptor> rules() {
		return analysisService.rules();
	}
}
