package com.newgen.propertyanalyzer.template;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HtmlCrossCheckResult {

	private final boolean htmlProvided;
	private final String htmlFileName;
	private final boolean allCrossChecksPassed;
	private final int totalElementsCount;
	private final int matchedCount;
	private final int missingInHtmlCount;
	private final int unmappedInPropertyCount;
	private final int sqlMismatchCount;
	private final List<HtmlMappingItem> items;

	public HtmlCrossCheckResult(boolean htmlProvided, String htmlFileName, boolean allCrossChecksPassed,
			int totalElementsCount, int matchedCount, int missingInHtmlCount, int unmappedInPropertyCount,
			int sqlMismatchCount, List<HtmlMappingItem> items) {
		this.htmlProvided = htmlProvided;
		this.htmlFileName = htmlFileName;
		this.allCrossChecksPassed = allCrossChecksPassed;
		this.totalElementsCount = totalElementsCount;
		this.matchedCount = matchedCount;
		this.missingInHtmlCount = missingInHtmlCount;
		this.unmappedInPropertyCount = unmappedInPropertyCount;
		this.sqlMismatchCount = sqlMismatchCount;
		this.items = items == null ? Collections.<HtmlMappingItem>emptyList()
				: Collections.unmodifiableList(new ArrayList<HtmlMappingItem>(items));
	}

	public static HtmlCrossCheckResult notProvided() {
		return new HtmlCrossCheckResult(false, null, true, 0, 0, 0, 0, 0, Collections.<HtmlMappingItem>emptyList());
	}

	public boolean isHtmlProvided() {
		return htmlProvided;
	}

	public String getHtmlFileName() {
		return htmlFileName;
	}

	public boolean isAllCrossChecksPassed() {
		return allCrossChecksPassed;
	}

	public int getTotalElementsCount() {
		return totalElementsCount;
	}

	public int getMatchedCount() {
		return matchedCount;
	}

	public int getMissingInHtmlCount() {
		return missingInHtmlCount;
	}

	public int getUnmappedInPropertyCount() {
		return unmappedInPropertyCount;
	}

	public int getSqlMismatchCount() {
		return sqlMismatchCount;
	}

	public List<HtmlMappingItem> getItems() {
		return items;
	}
}
