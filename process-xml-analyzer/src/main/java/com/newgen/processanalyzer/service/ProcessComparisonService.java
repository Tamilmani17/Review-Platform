package com.newgen.processanalyzer.service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Service;

import com.newgen.processanalyzer.detector.DetectorRegistry;
import com.newgen.processanalyzer.diff.XmlUnitDiffEngine;
import com.newgen.processanalyzer.model.ChangeType;
import com.newgen.processanalyzer.model.ProcessComparisonResult;
import com.newgen.processanalyzer.model.ProcessFileDiff;
import com.newgen.processanalyzer.model.XmlDifference;
import com.newgen.processanalyzer.zip.ProcessInventory;
import com.newgen.processanalyzer.zip.ProcessXmlFile;
import com.newgen.processanalyzer.zip.ProcessZipExtractor;

@Service
public class ProcessComparisonService {

    private final ProcessZipExtractor zipExtractor;
    private final XmlUnitDiffEngine diffEngine;
    private final DetectorRegistry detectorRegistry;

    public ProcessComparisonService() {
        this.zipExtractor = new ProcessZipExtractor();
        this.diffEngine = new XmlUnitDiffEngine();
        this.detectorRegistry = new DetectorRegistry();
    }

    public ProcessComparisonResult compareZips(String beforeName, byte[] beforeBytes, String afterName, byte[] afterBytes)
            throws IOException {
        ProcessInventory beforeInv = zipExtractor.extract(beforeName, beforeBytes);
        ProcessInventory afterInv = zipExtractor.extract(afterName, afterBytes);
        return compareInventories(beforeInv, afterInv);
    }

    public ProcessComparisonResult compareZips(File beforeFile, File afterFile) throws IOException {
        ProcessInventory beforeInv = zipExtractor.extract(beforeFile);
        ProcessInventory afterInv = zipExtractor.extract(afterFile);
        return compareInventories(beforeInv, afterInv);
    }

    public ProcessComparisonResult compareZips(String beforeName, InputStream beforeStream, String afterName,
            InputStream afterStream) throws IOException {
        ProcessInventory beforeInv = zipExtractor.extract(beforeName, beforeStream);
        ProcessInventory afterInv = zipExtractor.extract(afterName, afterStream);
        return compareInventories(beforeInv, afterInv);
    }

    public ProcessComparisonResult compareInventories(ProcessInventory beforeInventory, ProcessInventory afterInventory) {
        Set<String> allFiles = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        if (beforeInventory != null) {
            allFiles.addAll(beforeInventory.getFileNames());
        }
        if (afterInventory != null) {
            allFiles.addAll(afterInventory.getFileNames());
        }

        List<ProcessFileDiff> fileDiffs = new ArrayList<ProcessFileDiff>();

        for (String fileName : allFiles) {
            ProcessXmlFile beforeFile = beforeInventory != null ? beforeInventory.getFile(fileName) : null;
            ProcessXmlFile afterFile = afterInventory != null ? afterInventory.getFile(fileName) : null;

            String beforeXml = beforeFile != null ? beforeFile.getXmlString() : null;
            String afterXml = afterFile != null ? afterFile.getXmlString() : null;

            if (beforeFile == null && afterFile != null) {
                // File Added
                List<XmlDifference> diffs = diffEngine.compare(fileName, null, afterXml);
                fileDiffs.add(new ProcessFileDiff(fileName, ChangeType.ADDED, false, diffs.size(), null, afterXml, diffs));
            } else if (beforeFile != null && afterFile == null) {
                // File Removed
                List<XmlDifference> diffs = diffEngine.compare(fileName, beforeXml, null);
                fileDiffs.add(new ProcessFileDiff(fileName, ChangeType.REMOVED, false, diffs.size(), beforeXml, null, diffs));
            } else {
                // Present in both - compare XML
                List<XmlDifference> diffs = diffEngine.compare(fileName, beforeXml, afterXml);
                boolean identical = diffs.isEmpty();
                fileDiffs.add(new ProcessFileDiff(fileName, ChangeType.MODIFIED, identical, diffs.size(), beforeXml, afterXml, diffs));
            }
        }

        return detectorRegistry.analyze(beforeInventory, afterInventory, fileDiffs);
    }
}
