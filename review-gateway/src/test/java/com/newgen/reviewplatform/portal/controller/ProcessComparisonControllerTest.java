package com.newgen.reviewplatform.portal.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.newgen.reviewplatform.portal.ReviewPortalApplication;

@SpringBootTest(classes = ReviewPortalApplication.class)
@AutoConfigureMockMvc
public class ProcessComparisonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void testCompareEndpoint() throws Exception {
        String beforeXml = "<PMWActivityTable>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>1</ActivityId>\n" +
                "\t\t<ActivityType>1</ActivityType>\n" +
                "\t\t<ActivityName>Start</ActivityName>\n" +
                "\t</RowData>\n" +
                "</PMWActivityTable>";

        String afterXml = "<PMWActivityTable>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>1</ActivityId>\n" +
                "\t\t<ActivityType>1</ActivityType>\n" +
                "\t\t<ActivityName>Start</ActivityName>\n" +
                "\t</RowData>\n" +
                "\t<RowData>\n" +
                "\t\t<ActivityId>2</ActivityId>\n" +
                "\t\t<ActivityType>10</ActivityType>\n" +
                "\t\t<ActivityName>checker</ActivityName>\n" +
                "\t</RowData>\n" +
                "</PMWActivityTable>";

        byte[] beforeZip = createZip("PMWActivityTable.xml", beforeXml);
        byte[] afterZip = createZip("PMWActivityTable.xml", afterXml);

        MockMultipartFile beforePart = new MockMultipartFile("beforeZip", "before.zip", "application/zip", beforeZip);
        MockMultipartFile afterPart = new MockMultipartFile("afterZip", "after.zip", "application/zip", afterZip);

        mockMvc.perform(multipart("/api/v1/process/compare")
                .file(beforePart)
                .file(afterPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.totalAdded").value(1))
                .andExpect(jsonPath("$.businessChanges[0].objectName").value("checker"))
                .andExpect(jsonPath("$.businessChanges[0].objectId").value("2"))
                .andExpect(jsonPath("$.businessChanges[0].category").value("WORKSTEP"))
                .andExpect(jsonPath("$.businessChanges[0].changeType").value("ADDED"));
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
