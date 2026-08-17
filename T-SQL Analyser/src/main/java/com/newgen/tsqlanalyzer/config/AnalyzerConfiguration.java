package com.newgen.tsqlanalyzer.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.newgen.tsqlanalyzer.core.QualityGatePolicy;
import com.newgen.tsqlanalyzer.core.SqlAnalyzerEngine;

@Configuration
public class AnalyzerConfiguration {

	@Bean
	SqlAnalyzerEngine sqlAnalyzerEngine(AnalyzerProperties properties) {
		AnalyzerProperties.QualityGate gate = properties.getQualityGate();
		QualityGatePolicy policy = new QualityGatePolicy(gate.getMaxCritical(), gate.getMaxMajor(),
				gate.getMaxComplexityScore());
		return new SqlAnalyzerEngine(policy);
	}
}
