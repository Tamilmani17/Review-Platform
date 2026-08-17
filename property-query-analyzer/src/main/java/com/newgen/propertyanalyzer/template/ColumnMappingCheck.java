package com.newgen.propertyanalyzer.template;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ColumnMappingCheck {

	public enum MappingType {
		GRID_COL_LBL, TEMP_DB_COL_MAPPING
	}

	private final String sectionName;
	private final MappingType mappingType;
	private final String tempColName;
	private final String dbColName;
	private final boolean matched;
	private final List<String> availableQueryColumns;
	private final int lineNumber;
	private final String message;

	public ColumnMappingCheck(String sectionName, MappingType mappingType, String tempColName, String dbColName,
			boolean matched, List<String> availableQueryColumns, int lineNumber, String message) {
		this.sectionName = sectionName;
		this.mappingType = mappingType;
		this.tempColName = tempColName;
		this.dbColName = dbColName;
		this.matched = matched;
		this.availableQueryColumns = availableQueryColumns == null ? Collections.<String>emptyList()
				: Collections.unmodifiableList(new ArrayList<String>(availableQueryColumns));
		this.lineNumber = lineNumber;
		this.message = message;
	}

	public String getSectionName() {
		return sectionName;
	}

	public MappingType getMappingType() {
		return mappingType;
	}

	public String getTempColName() {
		return tempColName;
	}

	public String getDbColName() {
		return dbColName;
	}

	public boolean isMatched() {
		return matched;
	}

	public List<String> getAvailableQueryColumns() {
		return availableQueryColumns;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public String getMessage() {
		return message;
	}
}
