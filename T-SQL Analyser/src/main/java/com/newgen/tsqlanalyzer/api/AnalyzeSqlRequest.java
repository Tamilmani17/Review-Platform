package com.newgen.tsqlanalyzer.api;

import javax.validation.constraints.NotBlank;

public class AnalyzeSqlRequest {

	private String fileName;

	@NotBlank(message = "sql must not be blank")
	private String sql;

	public AnalyzeSqlRequest() {
	}

	public AnalyzeSqlRequest(String fileName, String sql) {
		this.fileName = fileName;
		this.sql = sql;
	}

	public String getFileName() {
		return fileName;
	}

	public void setFileName(String fileName) {
		this.fileName = fileName;
	}

	public String getSql() {
		return sql;
	}

	public void setSql(String sql) {
		this.sql = sql;
	}
}