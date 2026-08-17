package com.newgen.processanalyzer.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ProcessFileDiff implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String fileName;
    private final ChangeType status;
    private final boolean identical;
    private final int differenceCount;
    private final String beforeXml;
    private final String afterXml;
    private final List<XmlDifference> rawDifferences;

    public ProcessFileDiff(String fileName, ChangeType status, boolean identical, int differenceCount,
            String beforeXml, String afterXml, List<XmlDifference> rawDifferences) {
        this.fileName = fileName == null ? "" : fileName;
        this.status = status;
        this.identical = identical;
        this.differenceCount = differenceCount;
        this.beforeXml = beforeXml;
        this.afterXml = afterXml;
        this.rawDifferences = rawDifferences == null ? Collections.<XmlDifference>emptyList()
                : Collections.unmodifiableList(new ArrayList<XmlDifference>(rawDifferences));
    }

    public String getFileName() {
        return fileName;
    }

    public ChangeType getStatus() {
        return status;
    }

    public boolean isIdentical() {
        return identical;
    }

    public int getDifferenceCount() {
        return differenceCount;
    }

    public String getBeforeXml() {
        return beforeXml;
    }

    public String getAfterXml() {
        return afterXml;
    }

    public List<XmlDifference> getRawDifferences() {
        return rawDifferences;
    }
}
