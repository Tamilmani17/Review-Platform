package com.newgen.tsqlanalyzer.service;

import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Paths;
import java.util.List;

import org.springframework.stereotype.Service;

import com.newgen.tsqlanalyzer.config.AnalyzerProperties;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;
import com.newgen.tsqlanalyzer.model.AnalysisResult;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;

@Service
public class AnalysisService {

	private final SqlAnalyzerEngine engine;
	private final AnalyzerProperties properties;

	public AnalysisService(SqlAnalyzerEngine engine, AnalyzerProperties properties) {
		this.engine = engine;
		this.properties = properties;
	}

	public AnalysisResult analyze(String fileName, String sql) {
		int byteCount = sql == null ? 0 : sql.getBytes(StandardCharsets.UTF_8).length;
		if (byteCount > properties.getMaxFileSizeBytes()) {
			throw new IllegalArgumentException(
					"SQL input exceeds the allowed size of " + properties.getMaxFileSizeBytes() + " bytes");
		}
		return engine.analyze(sanitizeFileName(fileName), sql);
	}

	public List<RuleDescriptor> rules() {
		return engine.rules();
	}

	private String sanitizeFileName(String fileName) {
		if (fileName == null || fileName.isEmpty()) {
			return "inline.sql";
		}
		try {
			String baseName = Paths.get(fileName).getFileName().toString();
			return baseName.isEmpty() ? "inline.sql" : baseName;
		} catch (InvalidPathException exception) {
			return "inline.sql";
		}
	}
}
