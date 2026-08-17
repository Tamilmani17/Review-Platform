package com.newgen.propertyanalyzer.parser;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.newgen.propertyanalyzer.model.PropertyEntry;

class PropertyFileParserTest {

	private final PropertyFileParser parser = new PropertyFileParser();

	@Test
	void parsesBasicKeyValuePairsWithVariousDelimiters() {
		String properties = "# Comment header\n"
				+ "app.name=Review Platform\n"
				+ "app.version:1.0.0\n"
				+ "app.description System for code quality\n";

		List<PropertyEntry> entries = parser.parse(properties);

		assertThat(entries).hasSize(3);
		assertThat(entries.get(0).getKey()).isEqualTo("app.name");
		assertThat(entries.get(0).getUnescapedValue()).isEqualTo("Review Platform");
		assertThat(entries.get(0).getStartLine()).isEqualTo(2);
		assertThat(entries.get(0).getEndLine()).isEqualTo(2);

		assertThat(entries.get(1).getKey()).isEqualTo("app.version");
		assertThat(entries.get(1).getUnescapedValue()).isEqualTo("1.0.0");
		assertThat(entries.get(1).getStartLine()).isEqualTo(3);

		assertThat(entries.get(2).getKey()).isEqualTo("app.description");
		assertThat(entries.get(2).getUnescapedValue()).isEqualTo("System for code quality");
		assertThat(entries.get(2).getStartLine()).isEqualTo(4);
	}

	@Test
	void tracksMultilineContinuationLinesAccurately() {
		String properties = "# Query with continuation\n"
				+ "user.query = SELECT Id, Name \\\n"
				+ "             FROM dbo.Users WITH (NOLOCK) \\\n"
				+ "             WHERE Active = 1\n"
				+ "\n"
				+ "app.timeout = 5000\n";

		List<PropertyEntry> entries = parser.parse(properties);

		assertThat(entries).hasSize(2);
		PropertyEntry queryEntry = entries.get(0);
		assertThat(queryEntry.getKey()).isEqualTo("user.query");
		assertThat(queryEntry.getStartLine()).isEqualTo(2);
		assertThat(queryEntry.getEndLine()).isEqualTo(4);
		assertThat(queryEntry.getUnescapedValue()).isEqualTo("SELECT Id, Name FROM dbo.Users WITH (NOLOCK) WHERE Active = 1");

		PropertyEntry timeoutEntry = entries.get(1);
		assertThat(timeoutEntry.getKey()).isEqualTo("app.timeout");
		assertThat(timeoutEntry.getStartLine()).isEqualTo(6);
		assertThat(timeoutEntry.getEndLine()).isEqualTo(6);
		assertThat(timeoutEntry.getUnescapedValue()).isEqualTo("5000");
	}

	@Test
	void handlesEscapeSequencesAndUnicode() {
		String properties = "message.welcome = Hello\\nWorld!\\tWelcome\\u0020All\n"
				+ "key\\:with\\:colon = value\\=with\\=equal\n";

		List<PropertyEntry> entries = parser.parse(properties);

		assertThat(entries).hasSize(2);
		assertThat(entries.get(0).getUnescapedValue()).isEqualTo("Hello\nWorld!\tWelcome All");
		assertThat(entries.get(1).getKey()).isEqualTo("key:with:colon");
		assertThat(entries.get(1).getUnescapedValue()).isEqualTo("value=with=equal");
	}

	@Test
	void ignoresEmptyLinesAndExclamationComments() {
		String properties = "! This is a comment\n"
				+ "\n"
				+ "   # Another comment\n"
				+ "\n"
				+ "valid.key = valid.value\n";

		List<PropertyEntry> entries = parser.parse(properties);

		assertThat(entries).hasSize(1);
		assertThat(entries.get(0).getKey()).isEqualTo("valid.key");
		assertThat(entries.get(0).getStartLine()).isEqualTo(5);
	}
}
