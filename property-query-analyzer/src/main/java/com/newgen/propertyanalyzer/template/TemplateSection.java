package com.newgen.propertyanalyzer.template;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.newgen.propertyanalyzer.model.PropertyEntry;

public final class TemplateSection {

	private final String name;
	private final int startLine;
	private int endLine;
	private final Map<String, PropertyEntry> entries;

	public TemplateSection(String name, int startLine) {
		this.name = name == null ? "" : name.trim();
		this.startLine = startLine;
		this.endLine = startLine;
		this.entries = new LinkedHashMap<String, PropertyEntry>();
	}

	public void addEntry(PropertyEntry entry) {
		if (entry != null) {
			entries.put(entry.getKey().toLowerCase(), entry);
			this.endLine = Math.max(this.endLine, entry.getEndLine());
		}
	}

	public String getName() {
		return name;
	}

	public int getStartLine() {
		return startLine;
	}

	public int getEndLine() {
		return endLine;
	}

	public void setEndLine(int endLine) {
		this.endLine = endLine;
	}

	public Map<String, PropertyEntry> getEntries() {
		return Collections.unmodifiableMap(entries);
	}

	public PropertyEntry getProperty(String key) {
		if (key == null) return null;
		return entries.get(key.toLowerCase());
	}

	public String getString(String key) {
		PropertyEntry pe = getProperty(key);
		return pe == null ? null : pe.getUnescapedValue();
	}

	public List<String> getStringList(String key) {
		String val = getString(key);
		if (val == null || val.trim().isEmpty()) {
			return Collections.emptyList();
		}
		String[] parts = val.split(",");
		List<String> list = new ArrayList<String>();
		for (String part : parts) {
			String trimmed = part.trim();
			if (!trimmed.isEmpty()) {
				list.add(trimmed);
			}
		}
		return list;
	}
}
