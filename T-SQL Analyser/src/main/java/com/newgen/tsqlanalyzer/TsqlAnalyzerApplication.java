package com.newgen.tsqlanalyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.newgen.tsqlanalyzer.config.AnalyzerProperties;

@SpringBootApplication
@EnableConfigurationProperties(AnalyzerProperties.class)
public class TsqlAnalyzerApplication {

	public static void main(String[] args) {
		SpringApplication.run(TsqlAnalyzerApplication.class, args);
	}
}
