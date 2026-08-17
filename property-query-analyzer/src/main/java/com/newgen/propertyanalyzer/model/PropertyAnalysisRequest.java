package com.newgen.propertyanalyzer.model;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public final class PropertyAnalysisRequest {

	@Size(max = 255, message = "File name must not exceed 255 characters")
	private String fileName;

	@NotBlank(message = "Properties content must not be blank")
	private String content;

	private String htmlFileName;
	private String htmlContent;

	public PropertyAnalysisRequest() {
	}

	public PropertyAnalysisRequest(String fileName, String content) {
		this(fileName, content, null, null);
	}

	public PropertyAnalysisRequest(String fileName, String content, String htmlFileName, String htmlContent) {
		this.fileName = fileName;
		this.content = content;
		this.htmlFileName = htmlFileName;
		this.htmlContent = htmlContent;
	}

	public String getFileName() {
		return fileName;
	}

	public void setFileName(String fileName) {
		this.fileName = fileName;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getHtmlFileName() {
		return htmlFileName;
	}

	public void setHtmlFileName(String htmlFileName) {
		this.htmlFileName = htmlFileName;
	}

	public String getHtmlContent() {
		return htmlContent;
	}

	public void setHtmlContent(String htmlContent) {
		this.htmlContent = htmlContent;
	}
}
