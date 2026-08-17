package com.newgen.processanalyzer.detector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.newgen.processanalyzer.model.BusinessCategory;
import com.newgen.processanalyzer.model.BusinessChange;
import com.newgen.processanalyzer.model.ChangeType;
import com.newgen.processanalyzer.model.ComparisonSummary;
import com.newgen.processanalyzer.model.ProcessComparisonResult;
import com.newgen.processanalyzer.model.ProcessFileDiff;
import com.newgen.processanalyzer.model.XmlDifference;
import com.newgen.processanalyzer.zip.ProcessInventory;
import com.newgen.processanalyzer.zip.ProcessXmlFile;

public class DetectorRegistry {

    private final List<BusinessChangeDetector> specializedDetectors;
    private final BusinessChangeDetector fallbackDetector;

    public DetectorRegistry() {
        this.specializedDetectors = new ArrayList<BusinessChangeDetector>();
        this.specializedDetectors.add(new WorkstepChangeDetector());
        this.specializedDetectors.add(new WorkstageLinkDetector());
        this.fallbackDetector = new GenericXmlChangeDetector();
    }

    public void registerDetector(BusinessChangeDetector detector) {
        if (detector != null && !specializedDetectors.contains(detector)) {
            specializedDetectors.add(0, detector); // Priority to custom detectors
        }
    }

    public ProcessComparisonResult analyze(ProcessInventory beforeInventory, ProcessInventory afterInventory,
            List<ProcessFileDiff> fileDiffs) {

        List<BusinessChange> allBusinessChanges = new ArrayList<BusinessChange>();
        Set<String> handledFiles = new HashSet<String>();

        // 1. Process specialized detectors for matching files
        for (ProcessFileDiff fileDiff : fileDiffs) {
            String fileName = fileDiff.getFileName();
            ProcessXmlFile beforeFile = beforeInventory != null ? beforeInventory.getFile(fileName) : null;
            ProcessXmlFile afterFile = afterInventory != null ? afterInventory.getFile(fileName) : null;

            boolean handledBySpecialized = false;
            for (BusinessChangeDetector detector : specializedDetectors) {
                if (detector.supports(fileName)) {
                    List<BusinessChange> changes = detector.detect(beforeFile, afterFile, fileDiff.getRawDifferences(),
                            beforeInventory, afterInventory);
                    if (changes != null && !changes.isEmpty()) {
                        allBusinessChanges.addAll(changes);
                        handledBySpecialized = true;
                    }
                }
            }

            if (handledBySpecialized) {
                handledFiles.add(fileName);
            }
        }

        // 2. Process fallback detector for any modified/added/removed files not yet handled
        for (ProcessFileDiff fileDiff : fileDiffs) {
            String fileName = fileDiff.getFileName();
            if (!handledFiles.contains(fileName) && !fileDiff.isIdentical()) {
                ProcessXmlFile beforeFile = beforeInventory != null ? beforeInventory.getFile(fileName) : null;
                ProcessXmlFile afterFile = afterInventory != null ? afterInventory.getFile(fileName) : null;

                List<BusinessChange> changes = fallbackDetector.detect(beforeFile, afterFile, fileDiff.getRawDifferences(),
                        beforeInventory, afterInventory);
                if (changes != null && !changes.isEmpty()) {
                    allBusinessChanges.addAll(changes);
                }
            }
        }

        // 3. Compute Summary Metrics
        int totalAdded = 0;
        int totalModified = 0;
        int totalRemoved = 0;
        int totalRights = 0;
        int totalMappings = 0;
        int totalWorksteps = 0;
        int totalDecisions = 0;
        int totalLinks = 0;
        int totalForms = 0;
        int totalVariables = 0;
        int totalTables = 0;

        for (BusinessChange bc : allBusinessChanges) {
            if (bc.getChangeType() == ChangeType.ADDED) totalAdded++;
            else if (bc.getChangeType() == ChangeType.MODIFIED) totalModified++;
            else if (bc.getChangeType() == ChangeType.REMOVED) totalRemoved++;

            if (bc.getCategory() == BusinessCategory.RIGHTS) totalRights++;
            else if (bc.getCategory() == BusinessCategory.FORM_FIELD_MAPPING) totalMappings++;
            else if (bc.getCategory() == BusinessCategory.WORKSTEP) totalWorksteps++;
            else if (bc.getCategory() == BusinessCategory.DECISION) totalDecisions++;
            else if (bc.getCategory() == BusinessCategory.ROUTING_LINK) totalLinks++;
            else if (bc.getCategory() == BusinessCategory.FORM || bc.getCategory() == BusinessCategory.FORM_FIELD) totalForms++;
            else if (bc.getCategory() == BusinessCategory.COMPLEX_VARIABLE || bc.getCategory() == BusinessCategory.QUEUE_VARIABLE) totalVariables++;
            else if (bc.getCategory() == BusinessCategory.EXT_TABLE || bc.getCategory() == BusinessCategory.EXT_TABLE_COLUMN) totalTables++;
        }

        int filesCompared = fileDiffs.size();
        int filesAdded = 0;
        int filesRemoved = 0;
        int filesModified = 0;
        int filesUnchanged = 0;

        for (ProcessFileDiff fd : fileDiffs) {
            if (fd.getStatus() == ChangeType.ADDED) filesAdded++;
            else if (fd.getStatus() == ChangeType.REMOVED) filesRemoved++;
            else if (fd.getStatus() == ChangeType.MODIFIED && !fd.isIdentical()) filesModified++;
            else filesUnchanged++;
        }

        ComparisonSummary summary = new ComparisonSummary(totalAdded, totalModified, totalRemoved, totalRights,
                totalMappings, totalWorksteps, totalDecisions, totalLinks, totalForms, totalVariables, totalTables,
                filesCompared, filesAdded, filesRemoved, filesModified, filesUnchanged);

        String beforeName = beforeInventory != null ? beforeInventory.getArchiveName() : "before.zip";
        String afterName = afterInventory != null ? afterInventory.getArchiveName() : "after.zip";

        return new ProcessComparisonResult(beforeName, afterName, summary, allBusinessChanges, fileDiffs);
    }
}
