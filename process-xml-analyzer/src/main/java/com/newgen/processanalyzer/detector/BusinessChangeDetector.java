package com.newgen.processanalyzer.detector;

import java.util.List;

import com.newgen.processanalyzer.model.BusinessChange;
import com.newgen.processanalyzer.model.XmlDifference;
import com.newgen.processanalyzer.zip.ProcessInventory;
import com.newgen.processanalyzer.zip.ProcessXmlFile;

public interface BusinessChangeDetector {

    boolean supports(String fileName);

    List<BusinessChange> detect(ProcessXmlFile beforeFile, ProcessXmlFile afterFile, List<XmlDifference> rawDiffs,
            ProcessInventory beforeInventory, ProcessInventory afterInventory);
}
