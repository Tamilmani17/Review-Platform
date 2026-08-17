package com.newgen.propertyanalyzer.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.newgen.propertyanalyzer.detector.SqlPropertyDetector;
import com.newgen.propertyanalyzer.parser.PropertyFileParser;
import com.newgen.propertyanalyzer.service.PropertyQueryAnalyzerService;
import com.newgen.tsqlanalyzer.core.QualityGateEvaluator;
import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;

@Configuration
public class PropertyAnalyzerConfiguration {

	@Bean
	@ConditionalOnMissingBean
	public PropertyFileParser propertyFileParser() {
		return new PropertyFileParser();
	}

	@Bean
	@ConditionalOnMissingBean
	public SqlPropertyDetector sqlPropertyDetector() {
		return new SqlPropertyDetector();
	}

	@Bean
	@ConditionalOnMissingBean
	public com.newgen.propertyanalyzer.template.TemplateConfigValidator templateConfigValidator() {
		return new com.newgen.propertyanalyzer.template.TemplateConfigValidator();
	}

	@Bean
	@ConditionalOnMissingBean
	public PropertyQueryAnalyzerService propertyQueryAnalyzerService(SqlAnalyzerEngine sqlAnalyzerEngine,
			PropertyFileParser propertyFileParser, SqlPropertyDetector sqlPropertyDetector,
			com.newgen.propertyanalyzer.template.TemplateConfigValidator templateConfigValidator) {
		return new PropertyQueryAnalyzerService(sqlAnalyzerEngine, propertyFileParser, sqlPropertyDetector,
				new QualityGateEvaluator(), QualityGatePolicy.defaults(), templateConfigValidator, java.time.Clock.systemUTC());
	}
}
