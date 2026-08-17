package com.newgen.processanalyzer.zip;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ProcessZipExtractor {

    private static final int BUFFER_SIZE = 8192;
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB per XML max

    public ProcessInventory extract(String archiveName, byte[] zipBytes) throws IOException {
        if (zipBytes == null || zipBytes.length == 0) {
            throw new IllegalArgumentException("ZIP byte array cannot be null or empty");
        }
        return extract(archiveName, new ByteArrayInputStream(zipBytes));
    }

    public ProcessInventory extract(File file) throws IOException {
        if (file == null || !file.exists()) {
            throw new IllegalArgumentException("ZIP file does not exist");
        }
        try (InputStream in = new FileInputStream(file)) {
            return extract(file.getName(), in);
        }
    }

    public ProcessInventory extract(String archiveName, InputStream inputStream) throws IOException {
        Map<String, ProcessXmlFile> files = new HashMap<String, ProcessXmlFile>();

        try (ZipInputStream zis = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zis.closeEntry();
                    continue;
                }

                String entryName = sanitizeFileName(entry.getName());
                // Only catalog XML, properties, or definition files
                if (isXmlOrConfigFile(entryName)) {
                    byte[] content = readStream(zis, MAX_FILE_SIZE);
                    ProcessXmlFile xmlFile = new ProcessXmlFile(entryName, content);
                    files.put(entryName, xmlFile);
                }
                zis.closeEntry();
            }
        }

        return new ProcessInventory(archiveName, files);
    }

    private static boolean isXmlOrConfigFile(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.endsWith(".xml") || lower.endsWith(".properties") || lower.endsWith(".html") || lower.endsWith(".json");
    }

    private static String sanitizeFileName(String name) {
        if (name == null) return "";
        // Normalize slashes and remove leading folder prefixes if nested
        String normalized = name.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        if (lastSlash >= 0) {
            return normalized.substring(lastSlash + 1);
        }
        return normalized;
    }

    private static byte[] readStream(InputStream in, long maxSize) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[BUFFER_SIZE];
        int nRead;
        long totalRead = 0;

        while ((nRead = in.read(data, 0, data.length)) != -1) {
            totalRead += nRead;
            if (totalRead > maxSize) {
                throw new IOException("ZIP entry exceeds maximum allowed size of " + maxSize + " bytes");
            }
            buffer.write(data, 0, nRead);
        }

        return buffer.toByteArray();
    }
}
