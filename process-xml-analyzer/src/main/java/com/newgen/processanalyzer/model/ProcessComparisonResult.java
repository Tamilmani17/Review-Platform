package com.newgen.processanalyzer.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ProcessComparisonResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String beforeFileName;
    private final String afterFileName;
    private final ComparisonSummary summary;
    private final List<BusinessChange> businessChanges;
    private final List<ProcessFileDiff> fileDiffs;

    public ProcessComparisonResult(String beforeFileName, String afterFileName, ComparisonSummary summary,
            List<BusinessChange> businessChanges, List<ProcessFileDiff> fileDiffs) {
        this.beforeFileName = beforeFileName == null ? "" : beforeFileName;
        this.afterFileName = afterFileName == null ? "" : afterFileName;
        this.summary = summary;
        this.businessChanges = businessChanges == null ? Collections.<BusinessChange>emptyList()
                : Collections.unmodifiableList(new ArrayList<BusinessChange>(businessChanges));
        this.fileDiffs = fileDiffs == null ? Collections.<ProcessFileDiff>emptyList()
                : Collections.unmodifiableList(new ArrayList<ProcessFileDiff>(fileDiffs));
    }

    public String getBeforeFileName() {
        return beforeFileName;
    }

    public String getAfterFileName() {
        return afterFileName;
    }

    public ComparisonSummary getSummary() {
        return summary;
    }

    public List<BusinessChange> getBusinessChanges() {
        return businessChanges;
    }

    public List<ProcessFileDiff> getFileDiffs() {
        return fileDiffs;
    }
}
