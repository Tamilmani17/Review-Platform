package com.newgen.tsqlanalyzer.core;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SqlMaskerTest {

	@Test
	void masksCommentsAndStringsWithoutChangingOffsets() {

		String sql = "SELECT '--not a comment' AS value; -- SELECT *\n"
				+ "/* outer /* nested */ comment */ SELECT [odd]]name] FROM dbo.T;";

		SqlMasker.MaskedSql masked = SqlMasker.mask(sql);

		assertThat(masked.getCodeOnly()).hasSameSizeAs(sql);

		assertThat(masked.getCommentsRemoved()).hasSameSizeAs(sql);

		assertThat(masked.getCodeOnly()).doesNotContain("not a comment", "outer", "nested");

		assertThat(masked.getCommentsRemoved()).contains("'--not a comment'");

		assertThat(masked.getCodeOnly()).contains("SELECT [odd]]name] FROM dbo.T");

		assertThat(countLines(masked.getCodeOnly())).isEqualTo(countLines(sql));
	}

	@Test
	void preservesNewlinesInsideLineAndBlockComments() {

		String sql = "SELECT 1; -- comment\n/* line one\nline two */\nSELECT 2;";

		SqlMasker.MaskedSql masked = SqlMasker.mask(sql);

		assertThat(masked.getCodeOnly()).hasSameSizeAs(sql);
		assertThat(countLines(masked.getCodeOnly())).isEqualTo(countLines(sql));
		assertThat(masked.getCodeOnly()).contains("\n");
	}

	private int countLines(String value) {

		return value.split("\\n", -1).length;
	}
}
