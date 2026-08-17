package com.newgen.processanalyzer.detector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.newgen.processanalyzer.model.BusinessCategory;
import com.newgen.processanalyzer.model.BusinessChange;
import com.newgen.processanalyzer.model.BusinessPropertyChange;
import com.newgen.processanalyzer.model.ChangeType;
import com.newgen.processanalyzer.model.XmlDifference;
import com.newgen.processanalyzer.zip.ProcessInventory;
import com.newgen.processanalyzer.zip.ProcessXmlFile;

public class GenericXmlChangeDetector implements BusinessChangeDetector {

    @Override
    public boolean supports(String fileName) {
        return true; // Fallback for all files
    }

    @Override
    public List<BusinessChange> detect(ProcessXmlFile beforeFile, ProcessXmlFile afterFile, List<XmlDifference> rawDiffs,
            ProcessInventory beforeInventory, ProcessInventory afterInventory) {
        List<BusinessChange> changes = new ArrayList<BusinessChange>();

        String fileName = afterFile != null ? afterFile.getFileName() : (beforeFile != null ? beforeFile.getFileName() : "Unknown.xml");

        if (beforeFile == null && afterFile != null) {
            // File added
            List<BusinessPropertyChange> props = Collections.singletonList(
                    new BusinessPropertyChange("File Status", null, "New configuration file added (" + afterFile.getSize() + " bytes)"));
            changes.add(new BusinessChange("CHG-FILE-ADD-" + fileName, BusinessCategory.OTHER, ChangeType.ADDED,
                    "Configuration File", fileName, fileName, "Added File: " + fileName,
                    "New XML configuration file added to process archive", fileName, "/", props, rawDiffs));
        } else if (beforeFile != null && afterFile == null) {
            // File removed
            List<BusinessPropertyChange> props = Collections.singletonList(
                    new BusinessPropertyChange("File Status", "Configuration file existed (" + beforeFile.getSize() + " bytes)", "Deleted"));
            changes.add(new BusinessChange("CHG-FILE-DEL-" + fileName, BusinessCategory.OTHER, ChangeType.REMOVED,
                    "Configuration File", fileName, fileName, "Removed File: " + fileName,
                    "XML configuration file removed from process archive", fileName, "/", props, rawDiffs));
        } else if (rawDiffs != null && !rawDiffs.isEmpty()) {
            // File modified
            List<BusinessPropertyChange> props = new ArrayList<BusinessPropertyChange>();
            props.add(new BusinessPropertyChange("File Name", fileName, fileName));
            props.add(new BusinessPropertyChange("Differences Detected", String.valueOf(rawDiffs.size()), String.valueOf(rawDiffs.size())));
            if (beforeFile != null && afterFile != null) {
                props.add(new BusinessPropertyChange("File Size", beforeFile.getSize() + " bytes", afterFile.getSize() + " bytes"));
            }

            changes.add(new BusinessChange("CHG-FILE-MOD-" + fileName, BusinessCategory.OTHER, ChangeType.MODIFIED,
                    "Configuration File", fileName, fileName, "Modified Configuration: " + fileName,
                    rawDiffs.size() + " technical difference(s) detected in " + fileName, fileName, "/", props, rawDiffs));
        }

        return changes;
    }
}
