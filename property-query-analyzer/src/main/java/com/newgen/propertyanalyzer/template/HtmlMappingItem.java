package com.newgen.propertyanalyzer.template;

public final class HtmlMappingItem {

	public enum Status {
		MATCHED,
		MISSING_IN_HTML,
		UNMAPPED_IN_PROPERTY,
		SQL_MISMATCH
	}

	public enum ItemType {
		PROPERTY_FIELD,
		DATA_GRID,
		EXTRA_HTML_TAG
	}

	private final String htmlPlaceholder;
	private final ItemType itemType;
	private final String propertySection;
	private final String propertyKey;
	private final String sqlColumn;
	private final Status status;
	private final String message;

	public HtmlMappingItem(String htmlPlaceholder, ItemType itemType, String propertySection, String propertyKey,
			String sqlColumn, Status status, String message) {
		this.htmlPlaceholder = htmlPlaceholder;
		this.itemType = itemType;
		this.propertySection = propertySection;
		this.propertyKey = propertyKey;
		this.sqlColumn = sqlColumn;
		this.status = status;
		this.message = message;
	}

	public String getHtmlPlaceholder() {
		return htmlPlaceholder;
	}

	public ItemType getItemType() {
		return itemType;
	}

	public String getPropertySection() {
		return propertySection;
	}

	public String getPropertyKey() {
		return propertyKey;
	}

	public String getSqlColumn() {
		return sqlColumn;
	}

	public Status getStatus() {
		return status;
	}

	public String getMessage() {
		return message;
	}

	public boolean isMatched() {
		return status == Status.MATCHED;
	}
}
