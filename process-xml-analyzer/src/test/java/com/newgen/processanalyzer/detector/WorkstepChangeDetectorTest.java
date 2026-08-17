package com.newgen.processanalyzer.detector;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.List;

import org.junit.Test;

import com.newgen.processanalyzer.model.BusinessCategory;
import com.newgen.processanalyzer.model.BusinessChange;
import com.newgen.processanalyzer.model.ChangeType;
import com.newgen.processanalyzer.model.ProcessComparisonResult;
import com.newgen.processanalyzer.service.ProcessComparisonService;

public class WorkstepChangeDetectorTest {

    private static final String BEFORE_ZIP_PATH = "D:\\Company\\Newgen\\Client\\Alrajhi\\CodeBase\\Custom\\Files for Gemini\\Process Review\\Adding new workstep\\Before\\DummyProcess.zip";
    private static final String AFTER_ZIP_PATH = "D:\\Company\\Newgen\\Client\\Alrajhi\\CodeBase\\Custom\\Files for Gemini\\Process Review\\Adding new workstep\\After\\DummyProcess.zip";

    @Test
    public void testDetectNewWorkstepAndModifiedDecision() throws Exception {
        File beforeZip = new File(BEFORE_ZIP_PATH);
        File afterZip = new File(AFTER_ZIP_PATH);

        if (!beforeZip.exists() || !afterZip.exists()) {
            System.out.println("Skipping test: DummyProcess.zip test files not found on disk at " + BEFORE_ZIP_PATH);
            return;
        }

        ProcessComparisonService service = new ProcessComparisonService();
        ProcessComparisonResult result = service.compareZips(beforeZip, afterZip);

        assertNotNull(result);
        assertNotNull(result.getSummary());

        // 1. Validate summary counts
        assertTrue("Total added changes should be at least 1", result.getSummary().getTotalAdded() >= 1);
        assertTrue("Total modified changes should be at least 1", result.getSummary().getTotalModified() >= 1);

        // 2. Validate added Workstep 'checker' (ActivityId: 5)
        boolean foundAddedChecker = false;
        boolean foundModifiedMakerDecision = false;
        boolean foundConnectionToChecker = false;

        for (BusinessChange bc : result.getBusinessChanges()) {
            if (bc.getCategory() == BusinessCategory.WORKSTEP && bc.getChangeType() == ChangeType.ADDED) {
                if ("checker".equalsIgnoreCase(bc.getObjectName()) && "5".equals(bc.getObjectId())) {
                    foundAddedChecker = true;
                    assertEquals("PMWActivityTable.xml", bc.getXmlFile());
                }
            } else if (bc.getCategory() == BusinessCategory.DECISION && bc.getChangeType() == ChangeType.MODIFIED) {
                if ("Maker Decision".equalsIgnoreCase(bc.getObjectName()) && "3".equals(bc.getObjectId())) {
                    foundModifiedMakerDecision = true;
                }
            } else if (bc.getCategory() == BusinessCategory.ROUTING_LINK && bc.getChangeType() == ChangeType.ADDED) {
                if (bc.getObjectName() != null && bc.getObjectName().contains("checker")) {
                    foundConnectionToChecker = true;
                }
            }
        }

        assertTrue("Should detect newly added Workstep 'checker' with ID 5", foundAddedChecker);
        assertTrue("Should detect modified Decision 'Maker Decision' with ID 3", foundModifiedMakerDecision);
        assertTrue("Should detect added connection link to 'checker'", foundConnectionToChecker);
    }
}
