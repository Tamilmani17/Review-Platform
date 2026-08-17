package com.newgen.reviewplatform.portal.controller;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.newgen.processanalyzer.model.ProcessComparisonResult;
import com.newgen.processanalyzer.service.ProcessComparisonService;

@RestController
@RequestMapping("/api/v1/process")
public class ProcessComparisonController {

    private final ProcessComparisonService comparisonService;

    public ProcessComparisonController() {
        this.comparisonService = new ProcessComparisonService();
    }

    public ProcessComparisonController(ProcessComparisonService comparisonService) {
        this.comparisonService = comparisonService != null ? comparisonService : new ProcessComparisonService();
    }

    @PostMapping(value = "/compare", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> compareProcesses(
            @RequestParam("beforeZip") MultipartFile beforeZip,
            @RequestParam("afterZip") MultipartFile afterZip) {

        if (beforeZip == null || beforeZip.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Before ZIP archive is required and cannot be empty.");
        }

        if (afterZip == null || afterZip.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("After ZIP archive is required and cannot be empty.");
        }

        try {
            String beforeName = beforeZip.getOriginalFilename() != null ? beforeZip.getOriginalFilename() : "before.zip";
            String afterName = afterZip.getOriginalFilename() != null ? afterZip.getOriginalFilename() : "after.zip";

            ProcessComparisonResult result = comparisonService.compareZips(
                    beforeName, beforeZip.getBytes(),
                    afterName, afterZip.getBytes());

            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to read or parse process ZIP archives: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error during process comparison: " + e.getMessage());
        }
    }
}
