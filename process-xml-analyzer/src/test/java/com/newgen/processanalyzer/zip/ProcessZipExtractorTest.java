package com.newgen.processanalyzer.zip;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Test;

import com.newgen.processanalyzer.model.BusinessCategory;
import com.newgen.processanalyzer.model.BusinessChange;
import com.newgen.processanalyzer.model.ChangeType;
import com.newgen.processanalyzer.model.ProcessComparisonResult;
import com.newgen.processanalyzer.service.ProcessComparisonService;

public class ProcessZipExtractorTest {

    @Test
    public void testInMemoryZipExtractionAndComparison() throws IOException {
        String beforeXml = "<PMWActivityTable>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>1</ActivityId>\n" +
                "\t\t<ActivityType>1</ActivityType>\n" +
                "\t\t<ActivityName>Start</ActivityName>\n" +
                "\t\t<TargetActivity>2</TargetActivity>\n" +
                "\t</RowData>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>2</ActivityId>\n" +
                "\t\t<ActivityType>10</ActivityType>\n" +
                "\t\t<ActivityName>Maker</ActivityName>\n" +
                "\t\t<TargetActivity>0</TargetActivity>\n" +
                "\t\t<Duration>0D12H0M</Duration>\n" +
                "\t</RowData>\n" +
                "</PMWActivityTable>";

        String afterXml = "<PMWActivityTable>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>1</ActivityId>\n" +
                "\t\t<ActivityType>1</ActivityType>\n" +
                "\t\t<ActivityName>Start</ActivityName>\n" +
                "\t\t<TargetActivity>2</TargetActivity>\n" +
                "\t</RowData>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>2</ActivityId>\n" +
                "\t\t<ActivityType>10</ActivityType>\n" +
                "\t\t<ActivityName>Maker</ActivityName>\n" +
                "\t\t<TargetActivity>3</TargetActivity>\n" +
                "\t\t<Duration>0D24H0M</Duration>\n" +
                "\t</RowData>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>3</ActivityId>\n" +
                "\t\t<ActivityType>10</ActivityType>\n" +
                "\t\t<ActivityName>Document Verification</ActivityName>\n" +
                "\t\t<TargetActivity>0</TargetActivity>\n" +
                "\t\t<Duration>0D48H0M</Duration>\n" +
                "\t</RowData>\n" +
                "</PMWActivityTable>";

        byte[] beforeZip = createZip("PMWActivityTable.xml", beforeXml);
        byte[] afterZip = createZip("PMWActivityTable.xml", afterXml);

        ProcessComparisonService service = new ProcessComparisonService();
        ProcessComparisonResult result = service.compareZips("before.zip", beforeZip, "after.zip", afterZip);

        assertNotNull(result);
        assertEquals(1, result.getSummary().getTotalAdded());
        assertEquals(1, result.getSummary().getTotalModified());
        assertEquals(0, result.getSummary().getTotalRemoved());

        List<BusinessChange> changes = result.getBusinessChanges();
        assertEquals(2, changes.size());

        // Check added workstep
        BusinessChange added = changes.get(0);
        assertEquals(BusinessCategory.WORKSTEP, added.getCategory());
        assertEquals(ChangeType.ADDED, added.getChangeType());
        assertEquals("Document Verification", added.getObjectName());
        assertEquals("3", added.getObjectId());

        // Check modified workstep
        BusinessChange modified = changes.get(1);
        assertEquals(BusinessCategory.WORKSTEP, modified.getCategory());
        assertEquals(ChangeType.MODIFIED, modified.getChangeType());
        assertEquals("Maker", modified.getObjectName());
        assertEquals("2", modified.getObjectId());
    }

    private static byte[] createZip(String fileName, String content) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            ZipEntry entry = new ZipEntry(fileName);
            zos.putNextEntry(entry);
            zos.write(content.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return baos.toByteArray();
    }
}
