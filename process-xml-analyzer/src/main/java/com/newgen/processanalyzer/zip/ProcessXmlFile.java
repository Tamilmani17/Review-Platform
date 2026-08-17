package com.newgen.processanalyzer.zip;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;

public final class ProcessXmlFile implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String fileName;
    private final byte[] content;
    private final String xmlString;
    private final long size;

    public ProcessXmlFile(String fileName, byte[] content) {
        this.fileName = fileName;
        this.content = content == null ? new byte[0] : content;
        this.xmlString = new String(this.content, StandardCharsets.UTF_8);
        this.size = this.content.length;
    }

    public ProcessXmlFile(String fileName, String xmlString) {
        this.fileName = fileName;
        this.xmlString = xmlString == null ? "" : xmlString;
        this.content = this.xmlString.getBytes(StandardCharsets.UTF_8);
        this.size = this.content.length;
    }

    public String getFileName() {
        return fileName;
    }

    public byte[] getContent() {
        return content;
    }

    public String getXmlString() {
        return xmlString;
    }

    public long getSize() {
        return size;
    }

    public boolean isEmpty() {
        return xmlString.trim().isEmpty();
    }
}
