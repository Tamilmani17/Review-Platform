package com.newgen.reviewplatform.portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.context.annotation.Import;

import com.newgen.processanalyzer.service.ProcessComparisonService;
import com.newgen.reviewplatform.portal.controller.ProcessComparisonController;
import com.newgen.propertyanalyzer.api.PropertyAnalysisController;
import com.newgen.propertyanalyzer.config.PropertyAnalyzerConfiguration;
import com.newgen.propertyanalyzer.service.PropertyQueryAnalyzerService;
import com.newgen.tsqlanalyzer.api.AnalysisController;
import com.newgen.tsqlanalyzer.api.ApiExceptionHandler;
import com.newgen.tsqlanalyzer.config.AnalyzerConfiguration;
import com.newgen.tsqlanalyzer.config.AnalyzerProperties;
import com.newgen.tsqlanalyzer.service.AnalysisService;

/** Single servlet application for local use or JBoss WAR deployment. */
@SpringBootApplication
@EnableConfigurationProperties(AnalyzerProperties.class)
@Import({
		AnalyzerConfiguration.class, AnalysisService.class, AnalysisController.class, ApiExceptionHandler.class,
		PropertyAnalyzerConfiguration.class, PropertyAnalysisController.class,
		ProcessComparisonService.class, ProcessComparisonController.class
})
public class ReviewPortalApplication extends SpringBootServletInitializer {

	public static void main(String[] args) {
		SpringApplication.run(ReviewPortalApplication.class, args);
	}

	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
		return application.sources(ReviewPortalApplication.class);
	}
}
