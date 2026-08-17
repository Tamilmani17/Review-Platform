package com.newgen.processanalyzer.diff;

import java.util.ArrayList;
import java.util.List;

import org.xmlunit.builder.DiffBuilder;
import org.xmlunit.builder.Input;
import org.xmlunit.diff.Comparison;
import org.xmlunit.diff.ComparisonResult;
import org.xmlunit.diff.ComparisonType;
import org.xmlunit.diff.DefaultNodeMatcher;
import org.xmlunit.diff.Diff;
import org.xmlunit.diff.Difference;
import org.xmlunit.diff.DifferenceEvaluator;
import org.xmlunit.diff.ElementSelectors;

import com.newgen.processanalyzer.model.XmlDifference;

public class XmlUnitDiffEngine {

    public List<XmlDifference> compare(String fileName, String beforeXml, String afterXml) {
        List<XmlDifference> results = new ArrayList<XmlDifference>();

        if (beforeXml == null && afterXml == null) {
            return results;
        }

        if (beforeXml == null || beforeXml.trim().isEmpty()) {
            results.add(new XmlDifference(fileName, "/", "FILE_ADDED", null, "XML content added", null, afterXml));
            return results;
        }

        if (afterXml == null || afterXml.trim().isEmpty()) {
            results.add(new XmlDifference(fileName, "/", "FILE_REMOVED", "XML content removed", null, beforeXml, null));
            return results;
        }

        try {
            Diff diff = DiffBuilder.compare(Input.fromString(beforeXml))
                    .withTest(Input.fromString(afterXml))
                    .ignoreWhitespace()
                    .ignoreComments()
                    .withNodeMatcher(new DefaultNodeMatcher(
                            ElementSelectors.conditionalBuilder()
                                    .whenElementIsNamed("RowData").thenUse(ElementSelectors.byNameAndText)
                                    .elseUse(ElementSelectors.byName)
                                    .build()))
                    .withDifferenceEvaluator(new DifferenceEvaluator() {
                        @Override
                        public ComparisonResult evaluate(Comparison comparison, ComparisonResult outcome) {
                            if (outcome == ComparisonResult.EQUAL) {
                                return outcome;
                            }
                            // Ignore XML declaration differences
                            if (comparison.getType() == ComparisonType.XML_VERSION ||
                                    comparison.getType() == ComparisonType.XML_STANDALONE ||
                                    comparison.getType() == ComparisonType.XML_ENCODING) {
                                return ComparisonResult.EQUAL;
                            }
                            return outcome;
                        }
                    })
                    .build();

            for (Difference d : diff.getDifferences()) {
                Comparison c = d.getComparison();
                String xpath = c.getControlDetails().getXPath() != null ? c.getControlDetails().getXPath()
                        : (c.getTestDetails().getXPath() != null ? c.getTestDetails().getXPath() : "/");

                String beforeVal = c.getControlDetails().getValue() != null ? String.valueOf(c.getControlDetails().getValue()) : null;
                String afterVal = c.getTestDetails().getValue() != null ? String.valueOf(c.getTestDetails().getValue()) : null;

                String typeName = d.getComparison().getType().name();

                results.add(new XmlDifference(fileName, xpath, typeName, beforeVal, afterVal, null, null));
            }
        } catch (Exception e) {
            results.add(new XmlDifference(fileName, "/", "PARSING_DIFF", "Error comparing XML", e.getMessage(), beforeXml, afterXml));
        }

        return results;
    }
}
