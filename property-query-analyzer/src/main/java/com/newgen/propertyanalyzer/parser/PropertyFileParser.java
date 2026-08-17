package com.newgen.propertyanalyzer.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.newgen.propertyanalyzer.model.PropertyEntry;

/**
 * Line-number aware parser for Java .properties format.
 * Supports # and ! comments, =, :, and whitespace delimiters, line continuations with trailing backslash,
 * unicode escape sequences, and standard escape sequences.
 */
public final class PropertyFileParser {

	public List<PropertyEntry> parse(String content) {
		if (content == null || content.isEmpty()) {
			return Collections.emptyList();
		}

		String[] lines = content.split("\\r?\\n", -1);
		List<PropertyEntry> entries = new ArrayList<PropertyEntry>();

		String currentSection = "";
		int lineIndex = 0;
		while (lineIndex < lines.length) {
			String line = lines[lineIndex];
			int startLineNumber = lineIndex + 1;

			String trimmed = line.trim();
			if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) {
				lineIndex++;
				continue;
			}

			// Check for INI section header: [SectionName]
			if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() >= 2) {
				currentSection = trimmed.substring(1, trimmed.length() - 1).trim();
				lineIndex++;
				continue;
			}

			// Accumulate continuation lines if line ends with an unescaped backslash
			StringBuilder rawBuilder = new StringBuilder(line);
			int endLineNumber = startLineNumber;

			while (hasContinuation(rawBuilder.toString()) && (lineIndex + 1) < lines.length) {
				// Remove trailing continuation backslash
				removeTrailingContinuation(rawBuilder);
				lineIndex++;
				String nextLine = lines[lineIndex];
				endLineNumber = lineIndex + 1;

				// Skip leading whitespace of continuation line according to .properties spec
				int nextStart = 0;
				while (nextStart < nextLine.length() && Character.isWhitespace(nextLine.charAt(nextStart))) {
					nextStart++;
				}
				rawBuilder.append(nextLine.substring(nextStart));
			}

			String combinedRaw = rawBuilder.toString();
			PropertyEntry entry = parseEntry(currentSection, combinedRaw, startLineNumber, endLineNumber);
			if (entry != null) {
				entries.add(entry);
			}

			lineIndex++;
		}

		return entries;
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

	private PropertyEntry parseEntry(String section, String line, int startLine, int endLine) {
		int len = line.length();
		int keyStart = 0;
		while (keyStart < len && Character.isWhitespace(line.charAt(keyStart))) {
			keyStart++;
		}
		if (keyStart >= len) {
			return null;
		}

		int keyEnd = keyStart;
		boolean escaped = false;
		int sepIndex = -1;

		while (keyEnd < len) {
			char c = line.charAt(keyEnd);
			if (c == '\\') {
				escaped = !escaped;
			} else if (!escaped) {
				if (c == '=' || c == ':') {
					sepIndex = keyEnd;
					break;
				} else if (Character.isWhitespace(c)) {
					sepIndex = keyEnd;
					break;
				}
			} else {
				escaped = false;
			}
			keyEnd++;
		}

		String rawKey;
		String rawValue;
		int valueStart;

		if (sepIndex == -1) {
			rawKey = line.substring(keyStart);
			rawValue = "";
			valueStart = len;
		} else {
			rawKey = line.substring(keyStart, sepIndex);
			int valIndex = sepIndex;
			// Skip whitespace after key
			while (valIndex < len && Character.isWhitespace(line.charAt(valIndex))) {
				valIndex++;
			}
			// Skip separator = or : if present
			if (valIndex < len && (line.charAt(valIndex) == '=' || line.charAt(valIndex) == ':')) {
				valIndex++;
				while (valIndex < len && Character.isWhitespace(line.charAt(valIndex))) {
					valIndex++;
				}
			}
			valueStart = valIndex;
			rawValue = valIndex < len ? line.substring(valIndex) : "";
		}

		String key = unescape(rawKey);
		String displayKey = (section != null && !section.isEmpty()) ? "[" + section + "]." + key : key;
		String value = unescape(rawValue);

		return new PropertyEntry(section, displayKey, rawValue, value, startLine, endLine, keyStart + 1, valueStart + 1);
	}

	public static String unescape(String text) {
		if (text == null || text.indexOf('\\') == -1) {
			return text;
		}

		StringBuilder out = new StringBuilder(text.length());
		int len = text.length();
		int i = 0;

		while (i < len) {
			char c = text.charAt(i);
			if (c == '\\' && i + 1 < len) {
				i++;
				char next = text.charAt(i);
				switch (next) {
				case 't':
					out.append('\t');
					break;
				case 'r':
					out.append('\r');
					break;
				case 'n':
					out.append('\n');
					break;
				case 'f':
					out.append('\f');
					break;
				case 'u':
					if (i + 4 < len) {
						String hex = text.substring(i + 1, i + 5);
						try {
							out.append((char) Integer.parseInt(hex, 16));
							i += 4;
						} catch (NumberFormatException e) {
							out.append('\\').append('u').append(hex);
							i += 4;
						}
					} else {
						out.append('\\').append(next);
					}
					break;
				case '=':
				case ':':
				case '#':
				case '!':
				case '\\':
				case ' ':
				default:
					out.append(next);
					break;
				}
			} else {
				out.append(c);
			}
			i++;
		}

		return out.toString();
	}
}
