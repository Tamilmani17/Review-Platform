package com.newgen.propertyanalyzer.template;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.newgen.propertyanalyzer.model.PropertyEntry;
import com.newgen.propertyanalyzer.parser.PropertyFileParser;

public final class TemplatePropertyParser {

	private static final Pattern SECTION_PATTERN = Pattern.compile("^\\s*\\[([^\\]]+)\\]\\s*$");
	private final PropertyFileParser lineParser;

	public TemplatePropertyParser() {
		this(new PropertyFileParser());
	}

	public TemplatePropertyParser(PropertyFileParser lineParser) {
		this.lineParser = lineParser;
	}

	public boolean isTemplateDocument(String content) {
		if (content == null) return false;
		return content.contains("[TemplateDetails]") || content.contains("[TableNames]") || content.contains("[Grids]");
	}

	public Map<String, TemplateSection> parseSections(String content) {
		Map<String, TemplateSection> sections = new LinkedHashMap<String, TemplateSection>();
		if (content == null || content.isEmpty()) {
			return sections;
		}

		String[] lines = content.split("\\r?\\n", -1);
		TemplateSection currentSection = null;
		int sectionStartLine = 1;

		int i = 0;
		while (i < lines.length) {
			String line = lines[i];
			int oneBasedLine = i + 1;
			String trimmed = line.trim();

			if (trimmed.startsWith("#") || trimmed.startsWith("!")) {
				i++;
				continue;
			}

			Matcher sectionMatcher = SECTION_PATTERN.matcher(trimmed);
			if (sectionMatcher.matches()) {
				String sectionName = sectionMatcher.group(1).trim();
				currentSection = new TemplateSection(sectionName, oneBasedLine);
				sections.put(sectionName.toLowerCase(), currentSection);
				i++;
				continue;
			}

			if (trimmed.isEmpty()) {
				i++;
				continue;
			}

			// Key-value pair within section
			int startLine = oneBasedLine;
			StringBuilder rawBuilder = new StringBuilder(line);

			while (hasContinuation(rawBuilder.toString()) && (i + 1) < lines.length) {
				removeTrailingContinuation(rawBuilder);
				i++;
				String nextLine = lines[i];
				int nextStart = 0;
				while (nextStart < nextLine.length() && Character.isWhitespace(nextLine.charAt(nextStart))) {
					nextStart++;
				}
				rawBuilder.append(nextLine.substring(nextStart));
			}

			int endLine = i + 1;
			PropertyEntry entry = parsePropertyEntry(rawBuilder.toString(), startLine, endLine);
			if (entry != null) {
				if (currentSection == null) {
					currentSection = new TemplateSection("GLOBAL", startLine);
					sections.put("global", currentSection);
				}
				currentSection.addEntry(entry);
			}

			i++;
		}

		return sections;
	}

	private boolean hasContinuation(String text) {
		int backslashCount = 0;
		for (int i = text.length() - 1; i >= 0; i--) {
			if (text.charAt(i) == '\\') {
				backslashCount++;
			} else {
				break;
			}
		}
		return (backslashCount % 2) != 0;
	}

	private void removeTrailingContinuation(StringBuilder sb) {
		for (int i = sb.length() - 1; i >= 0; i--) {
			if (sb.charAt(i) == '\\') {
				sb.deleteCharAt(i);
				break;
			}
		}
	}

	private PropertyEntry parsePropertyEntry(String line, int startLine, int endLine) {
		int len = line.length();
		int keyStart = 0;
		while (keyStart < len && Character.isWhitespace(line.charAt(keyStart))) {
			keyStart++;
		}
		if (keyStart >= len) {
			return null;
		}

		int sepIndex = -1;
		for (int k = keyStart; k < len; k++) {
			char c = line.charAt(k);
			if (c == '=' || c == ':') {
				sepIndex = k;
				break;
			}
		}

		String key;
		String rawValue;
		if (sepIndex == -1) {
			key = line.substring(keyStart).trim();
			rawValue = "";
		} else {
			key = line.substring(keyStart, sepIndex).trim();
			int valStart = sepIndex + 1;
			while (valStart < len && Character.isWhitespace(line.charAt(valStart))) {
				valStart++;
			}
			rawValue = valStart < len ? line.substring(valStart) : "";
		}

		String unescaped = PropertyFileParser.unescape(rawValue);
		return new PropertyEntry(key, rawValue, unescaped, startLine, endLine, keyStart + 1, sepIndex + 2);
	}
}
