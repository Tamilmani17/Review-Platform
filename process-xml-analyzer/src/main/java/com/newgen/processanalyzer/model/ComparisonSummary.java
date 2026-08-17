package com.newgen.processanalyzer.model;

import java.io.Serializable;

public final class ComparisonSummary implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int totalAdded;
    private final int totalModified;
    private final int totalRemoved;
    private final int totalRights;
    private final int totalMappings;
    private final int totalWorksteps;
    private final int totalDecisions;
    private final int totalLinks;
    private final int totalForms;
    private final int totalVariables;
    private final int totalTables;

    private final int filesCompared;
    private final int filesAdded;
    private final int filesRemoved;
    private final int filesModified;
    private final int filesUnchanged;

    public ComparisonSummary(int totalAdded, int totalModified, int totalRemoved, int totalRights,
            int totalMappings, int totalWorksteps, int totalDecisions, int totalLinks, int totalForms,
            int totalVariables, int totalTables, int filesCompared, int filesAdded, int filesRemoved,
            int filesModified, int filesUnchanged) {
        this.totalAdded = totalAdded;
        this.totalModified = totalModified;
        this.totalRemoved = totalRemoved;
        this.totalRights = totalRights;
        this.totalMappings = totalMappings;
        this.totalWorksteps = totalWorksteps;
        this.totalDecisions = totalDecisions;
        this.totalLinks = totalLinks;
        this.totalForms = totalForms;
        this.totalVariables = totalVariables;
        this.totalTables = totalTables;
        this.filesCompared = filesCompared;
        this.filesAdded = filesAdded;
        this.filesRemoved = filesRemoved;
        this.filesModified = filesModified;
        this.filesUnchanged = filesUnchanged;
    }

    public int getTotalAdded() {
        return totalAdded;
    }

    public int getTotalModified() {
        return totalModified;
    }

    public int getTotalRemoved() {
        return totalRemoved;
    }

    public int getTotalRights() {
        return totalRights;
    }

    public int getTotalMappings() {
        return totalMappings;
    }

    public int getTotalWorksteps() {
        return totalWorksteps;
    }

    public int getTotalDecisions() {
        return totalDecisions;
    }

    public int getTotalLinks() {
        return totalLinks;
    }

    public int getTotalForms() {
        return totalForms;
    }

    public int getTotalVariables() {
        return totalVariables;
    }

    public int getTotalTables() {
        return totalTables;
    }

    public int getFilesCompared() {
        return filesCompared;
    }

    public int getFilesAdded() {
        return filesAdded;
    }

    public int getFilesRemoved() {
        return filesRemoved;
    }

    public int getFilesModified() {
        return filesModified;
    }

    public int getFilesUnchanged() {
        return filesUnchanged;
    }
}
