package com.newgen.propertyanalyzer.model;

import java.util.Objects;

public final class PropertyEntry {

	private final String section;
	private final String key;
	private final String rawValue;
	private final String unescapedValue;
	private final int startLine;
	private final int endLine;
	private final int keyColumn;
	private final int valueColumn;

	public PropertyEntry(String key, String rawValue, String unescapedValue, int startLine, int endLine, int keyColumn,
			int valueColumn) {
		this("", key, rawValue, unescapedValue, startLine, endLine, keyColumn, valueColumn);
	}

	public PropertyEntry(String section, String key, String rawValue, String unescapedValue, int startLine, int endLine,
			int keyColumn, int valueColumn) {
		this.section = section == null ? "" : section.trim();
		this.key = key == null ? "" : key.trim();
		this.rawValue = rawValue == null ? "" : rawValue;
		this.unescapedValue = unescapedValue == null ? "" : unescapedValue;
		this.startLine = startLine;
		this.endLine = endLine;
		this.keyColumn = keyColumn;
		this.valueColumn = valueColumn;
	}

	public String getSection() {
		return section;
	}

	public String getKey() {
		return key;
	}

	public String getRawValue() {
		return rawValue;
	}

	public String getUnescapedValue() {
		return unescapedValue;
	}

	public int getStartLine() {
		return startLine;
	}

	public int getEndLine() {
		return endLine;
	}

	public int getKeyColumn() {
		return keyColumn;
	}

	public int getValueColumn() {
		return valueColumn;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		PropertyEntry that = (PropertyEntry) o;
		return startLine == that.startLine && endLine == that.endLine && Objects.equals(key, that.key)
				&& Objects.equals(unescapedValue, that.unescapedValue);
	}

	@Override
	public int hashCode() {
		return Objects.hash(key, unescapedValue, startLine, endLine);
	}

	@Override
	public String toString() {
		return "PropertyEntry{" + "key='" + key + '\'' + ", startLine=" + startLine + ", endLine=" + endLine + '}';
	}
}
