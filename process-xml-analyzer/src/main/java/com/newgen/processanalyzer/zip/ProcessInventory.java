package com.newgen.processanalyzer.zip;

import java.io.Serializable;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class ProcessInventory implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String archiveName;
    private final Map<String, ProcessXmlFile> files;

    public ProcessInventory(String archiveName, Map<String, ProcessXmlFile> files) {
        this.archiveName = archiveName == null ? "process.zip" : archiveName;
        Map<String, ProcessXmlFile> sorted = new TreeMap<String, ProcessXmlFile>(String.CASE_INSENSITIVE_ORDER);
        if (files != null) {
            sorted.putAll(files);
        }
        this.files = Collections.unmodifiableMap(sorted);
    }

    public String getArchiveName() {
        return archiveName;
    }

    public Map<String, ProcessXmlFile> getFiles() {
        return files;
    }

    public ProcessXmlFile getFile(String fileName) {
        if (fileName == null) return null;
        return files.get(fileName);
    }

    public boolean hasFile(String fileName) {
        if (fileName == null) return false;
        return files.containsKey(fileName);
    }

    public Set<String> getFileNames() {
        return files.keySet();
    }

    public int getFileCount() {
        return files.size();
    }
}
