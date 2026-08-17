package com.newgen.processanalyzer.model;

import java.io.Serializable;

public final class XmlDifference implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String fileName;
    private final String xpath;
    private final String comparisonType;
    private final String beforeValue;
    private final String afterValue;
    private final String beforeXmlSnippet;
    private final String afterXmlSnippet;

    public XmlDifference(String fileName, String xpath, String comparisonType, String beforeValue, String afterValue,
            String beforeXmlSnippet, String afterXmlSnippet) {
        this.fileName = fileName == null ? "" : fileName;
        this.xpath = xpath == null ? "" : xpath;
        this.comparisonType = comparisonType == null ? "DIFFERENCE" : comparisonType;
        this.beforeValue = beforeValue;
        this.afterValue = afterValue;
        this.beforeXmlSnippet = beforeXmlSnippet;
        this.afterXmlSnippet = afterXmlSnippet;
    }

    public String getFileName() {
        return fileName;
    }

    public String getXpath() {
        return xpath;
    }

    public String getComparisonType() {
        return comparisonType;
    }

    public String getBeforeValue() {
        return beforeValue;
    }

    public String getAfterValue() {
        return afterValue;
    }

    public String getBeforeXmlSnippet() {
        return beforeXmlSnippet;
    }

    public String getAfterXmlSnippet() {
        return afterXmlSnippet;
    }
}
