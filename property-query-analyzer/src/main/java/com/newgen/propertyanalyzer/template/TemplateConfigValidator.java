package com.newgen.propertyanalyzer.template;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.newgen.propertyanalyzer.model.PropertyEntry;
import com.newgen.propertyanalyzer.parser.SqlQueryColumnExtractor;

public final class TemplateConfigValidator {

	private final TemplatePropertyParser parser;
	private final SqlQueryColumnExtractor columnExtractor;

	public TemplateConfigValidator() {
		this(new TemplatePropertyParser(), new SqlQueryColumnExtractor());
	}

	public TemplateConfigValidator(TemplatePropertyParser parser, SqlQueryColumnExtractor columnExtractor) {
		this.parser = parser;
		this.columnExtractor = columnExtractor;
	}

	public TemplateValidationResult validate(String content) {
		return validate(content, null, null);
	}

	public TemplateValidationResult validate(String content, String htmlFileName, String htmlContent) {
		if (!parser.isTemplateDocument(content)) {
			return TemplateValidationResult.notTemplate();
		}

		Map<String, TemplateSection> sections = parser.parseSections(content);
		List<RuleCheck> rules = new ArrayList<RuleCheck>();
		List<ColumnMappingCheck> mappingChecks = new ArrayList<ColumnMappingCheck>();

		boolean allPassed = true;

		// ---------------------------------------------------------------------
		// Rule 1: CONTAINS_GRIDS validation
		// ---------------------------------------------------------------------
		TemplateSection templateDetails = sections.get("templatedetails");
		String containsGridsVal = templateDetails != null ? templateDetails.getString("CONTAINS_GRIDS") : null;
		boolean containsGrids = "true".equalsIgnoreCase(containsGridsVal);

		TemplateSection gridsSection = sections.get("grids");

		if (containsGrids) {
			if (gridsSection != null) {
				rules.add(new RuleCheck(1, "CONTAINS_GRIDS Requirement", RuleCheck.Status.PASSED,
						"CONTAINS_GRIDS is set to TRUE and [Grids] section exists.",
						Collections.singletonList("Section [Grids] found at line " + gridsSection.getStartLine())));
			} else {
				allPassed = false;
				rules.add(new RuleCheck(1, "CONTAINS_GRIDS Requirement", RuleCheck.Status.FAILED,
						"CONTAINS_GRIDS is set to TRUE in [TemplateDetails], but [Grids] section is missing from the file!",
						Collections.singletonList("Add [Grids] section defining GridNames=...")));
			}
		} else {
			rules.add(new RuleCheck(1, "CONTAINS_GRIDS Requirement", RuleCheck.Status.PASSED,
					"CONTAINS_GRIDS is not TRUE (" + (containsGridsVal == null ? "not set" : containsGridsVal) + ").",
					Collections.<String>emptyList()));
		}

		// ---------------------------------------------------------------------
		// Rule 2: GridNames vs Grid Section Existence
		// ---------------------------------------------------------------------
		List<String> declaredGrids = new ArrayList<String>();
		if (gridsSection != null) {
			declaredGrids = gridsSection.getStringList("GridNames");
			if (declaredGrids.isEmpty()) {
				allPassed = false;
				rules.add(new RuleCheck(2, "GridNames Declaration", RuleCheck.Status.FAILED,
						"[Grids] section is present but GridNames property is empty or missing!",
						Collections.singletonList("Specify GridNames=grid1,grid2 in [Grids]")));
			} else {
				List<String> missingGridSections = new ArrayList<String>();
				List<String> foundGridSections = new ArrayList<String>();

				for (String gridName : declaredGrids) {
					TemplateSection gs = sections.get(gridName.toLowerCase(Locale.ROOT));
					if (gs == null) {
						missingGridSections.add(gridName);
					} else {
						foundGridSections.add(gridName + " (Line " + gs.getStartLine() + ")");
					}
				}

				if (missingGridSections.isEmpty()) {
					rules.add(new RuleCheck(2, "Grid Sections Existence", RuleCheck.Status.PASSED,
							"All " + declaredGrids.size() + " declared grid sections are present.",
							foundGridSections));
				} else {
					allPassed = false;
					rules.add(new RuleCheck(2, "Grid Sections Existence", RuleCheck.Status.FAILED,
							"Missing " + missingGridSections.size() + " grid section(s): " + String.join(", ", missingGridSections),
							Collections.singletonList("Missing sections: " + String.join(", ", missingGridSections))));
				}
			}
		} else {
			rules.add(new RuleCheck(2, "Grid Sections Existence", RuleCheck.Status.PASSED,
					"No [Grids] section configured.", Collections.<String>emptyList()));
		}

		// ---------------------------------------------------------------------
		// Rule 3: Grid col_lbl vs Query Columns (Bi-directional Exact Match)
		// ---------------------------------------------------------------------
		if (gridsSection != null && !declaredGrids.isEmpty()) {
			List<String> gridErrors = new ArrayList<String>();

			for (String gridName : declaredGrids) {
				TemplateSection gs = sections.get(gridName.toLowerCase(Locale.ROOT));
				if (gs == null) continue;

				List<String> colLabels = gs.getStringList("col_lbl");
				PropertyEntry queryEntry = getQueryEntry(gs);

				if (colLabels.isEmpty()) {
					allPassed = false;
					gridErrors.add("[" + gridName + "] col_lbl is missing or empty.");
					continue;
				}

				if (queryEntry == null || queryEntry.getUnescapedValue().trim().isEmpty()) {
					allPassed = false;
					gridErrors.add("[" + gridName + "] querry property is missing or empty.");
					continue;
				}

				Set<String> queryCols = columnExtractor.extractOutputColumns(queryEntry.getUnescapedValue());
				List<String> queryColsList = new ArrayList<String>(queryCols);
				Collections.sort(queryColsList);

				Set<String> mappedNormLabels = new HashSet<String>();

				// Check 1: Mapping -> Query (Every col_lbl must exist in SELECT list)
				for (String label : colLabels) {
					String normLabel = SqlQueryColumnExtractor.normalizeCol(label);
					mappedNormLabels.add(normLabel);
					boolean matched = queryCols.contains(normLabel);

					if (!matched) {
						allPassed = false;
						gridErrors.add("[" + gridName + "] Column '" + label + "' in col_lbl not found in query SELECT output list.");
					}

					mappingChecks.add(new ColumnMappingCheck(
							"[" + gridName + "]",
							ColumnMappingCheck.MappingType.GRID_COL_LBL,
							label,
							label,
							matched,
							queryColsList,
							gs.getStartLine(),
							matched ? "Matched query output column" : "Column '" + label + "' declared in col_lbl but missing from query SELECT output list"
					));
				}

				// Check 2: Query -> Mapping (Every column in SELECT list must be declared in col_lbl)
				for (String qCol : queryCols) {
					if (!mappedNormLabels.contains(qCol)) {
						allPassed = false;
						gridErrors.add("[" + gridName + "] Query returns column '" + qCol + "', but it is NOT defined in col_lbl mapping!");
						mappingChecks.add(new ColumnMappingCheck(
								"[" + gridName + "]",
								ColumnMappingCheck.MappingType.GRID_COL_LBL,
								"(Unmapped in col_lbl)",
								qCol,
								false,
								queryColsList,
								gs.getStartLine(),
								"Query returns column '" + qCol + "', but it is NOT declared in col_lbl mapping!"
						));
					}
				}
			}

			if (gridErrors.isEmpty()) {
				rules.add(new RuleCheck(3, "Grid Column Mapping (col_lbl)", RuleCheck.Status.PASSED,
						"All grid col_lbl column definitions and query SELECT columns match exactly.",
						Collections.singletonList("Verified all columns across " + declaredGrids.size() + " grid query/queries.")));
			} else {
				rules.add(new RuleCheck(3, "Grid Column Mapping (col_lbl)", RuleCheck.Status.FAILED,
						gridErrors.size() + " column mapping error(s) in grid definitions.",
						gridErrors));
			}
		}

		// ---------------------------------------------------------------------
		// Rule 4: TABLE_NAMES vs Table Section Existence
		// ---------------------------------------------------------------------
		TemplateSection tableNamesSection = sections.get("tablenames");
		List<String> declaredTables = new ArrayList<String>();

		if (tableNamesSection != null) {
			declaredTables = tableNamesSection.getStringList("TABLE_NAMES");
			if (declaredTables.isEmpty()) {
				allPassed = false;
				rules.add(new RuleCheck(4, "TABLE_NAMES Declaration", RuleCheck.Status.FAILED,
						"[TableNames] section is present but TABLE_NAMES property is empty or missing!",
						Collections.singletonList("Specify TABLE_NAMES=table1,table2 in [TableNames]")));
			} else {
				List<String> missingTableSections = new ArrayList<String>();
				List<String> foundTableSections = new ArrayList<String>();

				for (String tableName : declaredTables) {
					TemplateSection ts = sections.get(tableName.toLowerCase(Locale.ROOT));
					if (ts == null) {
						missingTableSections.add(tableName);
					} else {
						foundTableSections.add(tableName + " (Line " + ts.getStartLine() + ")");
					}
				}

				if (missingTableSections.isEmpty()) {
					rules.add(new RuleCheck(4, "Table Sections Existence", RuleCheck.Status.PASSED,
							"All " + declaredTables.size() + " declared table sections are present.",
							foundTableSections));
				} else {
					allPassed = false;
					rules.add(new RuleCheck(4, "Table Sections Existence", RuleCheck.Status.FAILED,
							"Missing " + missingTableSections.size() + " table section(s): " + String.join(", ", missingTableSections),
							Collections.singletonList("Missing sections: " + String.join(", ", missingTableSections))));
				}
			}
		} else {
			rules.add(new RuleCheck(4, "Table Sections Existence", RuleCheck.Status.PASSED,
					"No [TableNames] section configured.", Collections.<String>emptyList()));
		}

		// ---------------------------------------------------------------------
		// Rule 5: Table Column Mapping (TEMP_DB_COL_MAPPING vs Query Columns)
		// ---------------------------------------------------------------------
		Map<String, Set<String>> tableQueryColsMap = new java.util.HashMap<String, Set<String>>();

		if (tableNamesSection != null && !declaredTables.isEmpty()) {
			List<String> tableErrors = new ArrayList<String>();

			for (String tableName : declaredTables) {
				TemplateSection ts = sections.get(tableName.toLowerCase(Locale.ROOT));
				if (ts == null) continue;

				String mappingRaw = ts.getString("TEMP_DB_COL_MAPPING");
				PropertyEntry queryEntry = getQueryEntry(ts);

				if (mappingRaw == null || mappingRaw.trim().isEmpty()) {
					continue;
				}

				if (queryEntry == null || queryEntry.getUnescapedValue().trim().isEmpty()) {
					allPassed = false;
					tableErrors.add("[" + tableName + "] querry property is missing but TEMP_DB_COL_MAPPING is configured.");
					continue;
				}

				Set<String> queryCols = columnExtractor.extractOutputColumns(queryEntry.getUnescapedValue());
				tableQueryColsMap.put(tableName.toLowerCase(Locale.ROOT), queryCols);
				List<String> queryColsList = new ArrayList<String>(queryCols);
				Collections.sort(queryColsList);

				Set<String> mappedNormDbCols = new HashSet<String>();

				// Check 1: Mapping -> Query (Every db_col target in mapping must exist in SELECT list)
				String[] mappingItems = mappingRaw.split("#");
				for (String item : mappingItems) {
					String trimmedItem = item.trim();
					if (trimmedItem.isEmpty()) continue;

					String tempCol;
					String dbCol;
					if (trimmedItem.contains("=")) {
						String[] parts = trimmedItem.split("=", 2);
						tempCol = parts[0].trim();
						dbCol = parts[1].trim();
					} else {
						tempCol = trimmedItem;
						dbCol = trimmedItem;
					}

					String normDbCol = SqlQueryColumnExtractor.normalizeCol(dbCol);
					mappedNormDbCols.add(normDbCol);
					boolean matched = queryCols.contains(normDbCol);

					if (!matched) {
						allPassed = false;
						tableErrors.add("[" + tableName + "] Target db column '" + dbCol + "' in mapping '" + trimmedItem + "' not found in query SELECT columns.");
					}

					mappingChecks.add(new ColumnMappingCheck(
							"[" + tableName + "]",
							ColumnMappingCheck.MappingType.TEMP_DB_COL_MAPPING,
							tempCol,
							dbCol,
							matched,
							queryColsList,
							ts.getStartLine(),
							matched ? "Matched query output column" : "DB column '" + dbCol + "' not found in query SELECT list"
					));
				}

				// Check 2: Query -> Mapping (Every column in SELECT list must be mapped in TEMP_DB_COL_MAPPING)
				for (String qCol : queryCols) {
					if (!mappedNormDbCols.contains(qCol)) {
						allPassed = false;
						tableErrors.add("[" + tableName + "] Query returns column '" + qCol + "', but it is NOT mapped in TEMP_DB_COL_MAPPING!");
						mappingChecks.add(new ColumnMappingCheck(
								"[" + tableName + "]",
								ColumnMappingCheck.MappingType.TEMP_DB_COL_MAPPING,
								"(Unmapped in TEMP_DB_COL_MAPPING)",
								qCol,
								false,
								queryColsList,
								ts.getStartLine(),
								"Query returns column '" + qCol + "', but it is NOT mapped in TEMP_DB_COL_MAPPING!"
						));
					}
				}
			}

			if (tableErrors.isEmpty()) {
				rules.add(new RuleCheck(5, "Table Column Mapping (TEMP_DB_COL_MAPPING)", RuleCheck.Status.PASSED,
						"All TEMP_DB_COL_MAPPING targets and table query SELECT columns match exactly.",
						Collections.singletonList("Verified all mapped columns across table queries.")));
			} else {
				rules.add(new RuleCheck(5, "Table Column Mapping (TEMP_DB_COL_MAPPING)", RuleCheck.Status.FAILED,
						tableErrors.size() + " mapping target error(s) found in table queries.",
						tableErrors));
			}
		}

		// ---------------------------------------------------------------------
		// Rule 6: Section Integrity & Orphan Check
		// ---------------------------------------------------------------------
		Set<String> knownSections = new HashSet<String>(Arrays.asList("templatedetails", "tablenames", "grids", "global"));
		for (String g : declaredGrids) knownSections.add(g.toLowerCase(Locale.ROOT));
		for (String t : declaredTables) knownSections.add(t.toLowerCase(Locale.ROOT));

		List<String> undeclaredSections = new ArrayList<String>();
		for (String sName : sections.keySet()) {
			if (!knownSections.contains(sName)) {
				undeclaredSections.add("[" + sections.get(sName).getName() + "] (Line " + sections.get(sName).getStartLine() + ")");
			}
		}

		if (undeclaredSections.isEmpty()) {
			rules.add(new RuleCheck(6, "Section Integrity", RuleCheck.Status.PASSED,
					"All defined sections are properly referenced and structured.",
					Collections.singletonList("Total sections parsed: " + sections.size())));
		} else {
			rules.add(new RuleCheck(6, "Section Integrity", RuleCheck.Status.WARNING,
					undeclaredSections.size() + " section(s) defined in file but not declared in TABLE_NAMES or GridNames.",
					undeclaredSections));
		}

		// ---------------------------------------------------------------------
		// HTML Cross-Validation (Rules 7, 8, 9)
		// ---------------------------------------------------------------------
		HtmlCrossCheckResult htmlResult = HtmlCrossCheckResult.notProvided();

		if (htmlContent != null && !htmlContent.trim().isEmpty()) {
			List<HtmlMappingItem> htmlItems = new ArrayList<HtmlMappingItem>();
			String htmlLower = htmlContent.toLowerCase(Locale.ROOT);

			// Extract all ##tag## tokens from HTML
			java.util.regex.Pattern tagPattern = java.util.regex.Pattern.compile("##\\s*([A-Za-z0-9_]+)\\s*##");
			java.util.regex.Matcher tagMatcher = tagPattern.matcher(htmlContent);
			Set<String> htmlTagsFound = new HashSet<String>();
			Map<String, String> htmlOriginalTagMap = new java.util.LinkedHashMap<String, String>();

			while (tagMatcher.find()) {
				String rawTag = tagMatcher.group(1).trim();
				String normTag = rawTag.toLowerCase(Locale.ROOT);
				htmlTagsFound.add(normTag);
				htmlOriginalTagMap.putIfAbsent(normTag, rawTag);
			}

			Set<String> declaredPlaceholderKeys = new HashSet<String>();
			List<String> missingHtmlGrids = new ArrayList<String>();
			List<String> missingHtmlPlaceholders = new ArrayList<String>();
			List<String> unmappedHtmlTags = new ArrayList<String>();

			// Rule 7: Grid Name Verification in HTML
			if (!declaredGrids.isEmpty()) {
				for (String gridName : declaredGrids) {
					boolean foundInHtml = htmlLower.contains(gridName.toLowerCase(Locale.ROOT));
					TemplateSection gs = sections.get(gridName.toLowerCase(Locale.ROOT));
					int colCount = gs != null ? gs.getStringList("col_lbl").size() : 0;

					if (foundInHtml) {
						htmlItems.add(new HtmlMappingItem(
								gridName,
								HtmlMappingItem.ItemType.DATA_GRID,
								"[Grids]",
								gridName,
								"col_lbl (" + colCount + " columns)",
								HtmlMappingItem.Status.MATCHED,
								"Grid identifier present in HTML template"
						));
					} else {
						allPassed = false;
						missingHtmlGrids.add(gridName);
						htmlItems.add(new HtmlMappingItem(
								gridName,
								HtmlMappingItem.ItemType.DATA_GRID,
								"[Grids]",
								gridName,
								"col_lbl (" + colCount + " columns)",
								HtmlMappingItem.Status.MISSING_IN_HTML,
								"Grid '" + gridName + "' declared in [Grids], but NOT found in HTML template!"
						));
					}
				}

				if (missingHtmlGrids.isEmpty()) {
					rules.add(new RuleCheck(7, "HTML Grid Template Synchronization", RuleCheck.Status.PASSED,
							"All " + declaredGrids.size() + " declared grid(s) are present in the HTML template.",
							declaredGrids));
				} else {
					rules.add(new RuleCheck(7, "HTML Grid Template Synchronization", RuleCheck.Status.FAILED,
							missingHtmlGrids.size() + " grid(s) missing from HTML template: " + String.join(", ", missingHtmlGrids),
							missingHtmlGrids));
				}
			}

			// Rule 8: Property Placeholders (TEMP_DB_COL_MAPPING) in HTML
			for (String tableName : declaredTables) {
				TemplateSection ts = sections.get(tableName.toLowerCase(Locale.ROOT));
				if (ts == null) continue;

				String mappingRaw = ts.getString("TEMP_DB_COL_MAPPING");
				if (mappingRaw == null || mappingRaw.trim().isEmpty()) continue;

				Set<String> queryCols = tableQueryColsMap.get(tableName.toLowerCase(Locale.ROOT));
				if (queryCols == null) queryCols = Collections.emptySet();

				String[] mappingItems = mappingRaw.split("#");
				for (String item : mappingItems) {
					String trimmedItem = item.trim();
					if (trimmedItem.isEmpty()) continue;

					String tempCol;
					String dbCol;
					if (trimmedItem.contains("=")) {
						String[] parts = trimmedItem.split("=", 2);
						tempCol = parts[0].trim();
						dbCol = parts[1].trim();
					} else {
						tempCol = trimmedItem;
						dbCol = trimmedItem;
					}

					String normTempCol = tempCol.toLowerCase(Locale.ROOT);
					declaredPlaceholderKeys.add(normTempCol);

					String tagWithHashes = "##" + tempCol + "##";
					boolean inHtml = htmlTagsFound.contains(normTempCol) || htmlLower.contains("##" + normTempCol + "##");
					boolean inSql = queryCols.contains(SqlQueryColumnExtractor.normalizeCol(dbCol));

					if (inHtml && inSql) {
						htmlItems.add(new HtmlMappingItem(
								tagWithHashes,
								HtmlMappingItem.ItemType.PROPERTY_FIELD,
								"[" + tableName + "]",
								tempCol,
								dbCol,
								HtmlMappingItem.Status.MATCHED,
								"Placeholder " + tagWithHashes + " matched in HTML and bound to query column '" + dbCol + "'"
						));
					} else if (inHtml && !inSql) {
						allPassed = false;
						htmlItems.add(new HtmlMappingItem(
								tagWithHashes,
								HtmlMappingItem.ItemType.PROPERTY_FIELD,
								"[" + tableName + "]",
								tempCol,
								dbCol,
								HtmlMappingItem.Status.SQL_MISMATCH,
								"Placeholder " + tagWithHashes + " in HTML, but bound db_col '" + dbCol + "' is missing from query SELECT list!"
						));
					} else {
						allPassed = false;
						missingHtmlPlaceholders.add(tagWithHashes + " ([" + tableName + "])");
						htmlItems.add(new HtmlMappingItem(
								tagWithHashes,
								HtmlMappingItem.ItemType.PROPERTY_FIELD,
								"[" + tableName + "]",
								tempCol,
								dbCol,
								HtmlMappingItem.Status.MISSING_IN_HTML,
								"Placeholder '" + tagWithHashes + "' defined in [" + tableName + "] was NOT found in HTML template!"
						));
					}
				}
			}

			if (missingHtmlPlaceholders.isEmpty()) {
				rules.add(new RuleCheck(8, "HTML Placeholder Synchronization", RuleCheck.Status.PASSED,
						"All declared TEMP_DB_COL_MAPPING placeholders exist in the HTML template.",
						Collections.singletonList("Verified all property field placeholders.")));
			} else {
				rules.add(new RuleCheck(8, "HTML Placeholder Synchronization", RuleCheck.Status.FAILED,
						missingHtmlPlaceholders.size() + " placeholder(s) missing from HTML template.",
						missingHtmlPlaceholders));
			}

			// Rule 9: Extra / Unmapped Tags in HTML
			Set<String> declaredGridsLower = new HashSet<String>();
			for (String g : declaredGrids) declaredGridsLower.add(g.toLowerCase(Locale.ROOT));

			for (String tagLower : htmlTagsFound) {
				if (!declaredPlaceholderKeys.contains(tagLower) && !declaredGridsLower.contains(tagLower)) {
					allPassed = false;
					String origTag = htmlOriginalTagMap.get(tagLower);
					String fullTag = "##" + (origTag != null ? origTag : tagLower) + "##";
					unmappedHtmlTags.add(fullTag);

					htmlItems.add(new HtmlMappingItem(
							fullTag,
							HtmlMappingItem.ItemType.EXTRA_HTML_TAG,
							"(Not Declared)",
							"-",
							"-",
							HtmlMappingItem.Status.UNMAPPED_IN_PROPERTY,
							"HTML contains tag '" + fullTag + "', but it is NOT declared in any TEMP_DB_COL_MAPPING in the property file!"
					));
				}
			}

			if (unmappedHtmlTags.isEmpty()) {
				rules.add(new RuleCheck(9, "HTML Unmapped Tags Verification", RuleCheck.Status.PASSED,
						"No undeclared ##...## tags found in HTML template.",
						Collections.singletonList("All " + htmlTagsFound.size() + " HTML tags are mapped in properties.")));
			} else {
				rules.add(new RuleCheck(9, "HTML Unmapped Tags Verification", RuleCheck.Status.FAILED,
						unmappedHtmlTags.size() + " extra tag(s) in HTML not declared in property file: " + String.join(", ", unmappedHtmlTags),
						unmappedHtmlTags));
			}

			int matchedCount = 0;
			int missingInHtmlCount = 0;
			int unmappedInPropertyCount = 0;
			int sqlMismatchCount = 0;

			for (HtmlMappingItem item : htmlItems) {
				if (item.getStatus() == HtmlMappingItem.Status.MATCHED) matchedCount++;
				else if (item.getStatus() == HtmlMappingItem.Status.MISSING_IN_HTML) missingInHtmlCount++;
				else if (item.getStatus() == HtmlMappingItem.Status.UNMAPPED_IN_PROPERTY) unmappedInPropertyCount++;
				else if (item.getStatus() == HtmlMappingItem.Status.SQL_MISMATCH) sqlMismatchCount++;
			}

			boolean crossCheckPassed = (missingInHtmlCount == 0 && unmappedInPropertyCount == 0 && sqlMismatchCount == 0);
			htmlResult = new HtmlCrossCheckResult(
					true,
					htmlFileName != null ? htmlFileName : "template.html",
					crossCheckPassed,
					htmlItems.size(),
					matchedCount,
					missingInHtmlCount,
					unmappedInPropertyCount,
					sqlMismatchCount,
					htmlItems
			);
		}

		int totalMappings = mappingChecks.size();
		int matchedMappings = 0;
		for (ColumnMappingCheck c : mappingChecks) {
			if (c.isMatched()) matchedMappings++;
		}
		int failedMappings = totalMappings - matchedMappings;

		return new TemplateValidationResult(true, allPassed, rules, mappingChecks, totalMappings, matchedMappings, failedMappings, htmlResult);
	}

	private PropertyEntry getQueryEntry(TemplateSection section) {
		PropertyEntry pe = section.getProperty("querry");
		if (pe == null) {
			pe = section.getProperty("query");
		}
		return pe;
	}
}
