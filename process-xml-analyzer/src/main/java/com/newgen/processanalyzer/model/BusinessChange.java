package com.newgen.processanalyzer.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BusinessChange implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final BusinessCategory category;
    private final ChangeType changeType;
    private final String objectType;
    private final String objectId;
    private final String objectName;
    private final String title;
    private final String description;
    private final String xmlFile;
    private final String xpath;
    private final List<BusinessPropertyChange> propertyChanges;
    private final List<XmlDifference> technicalDifferences;

    public BusinessChange(String id, BusinessCategory category, ChangeType changeType, String objectType,
            String objectId, String objectName, String title, String description, String xmlFile, String xpath,
            List<BusinessPropertyChange> propertyChanges, List<XmlDifference> technicalDifferences) {
        this.id = id == null ? "" : id;
        this.category = category == null ? BusinessCategory.OTHER : category;
        this.changeType = changeType == null ? ChangeType.MODIFIED : changeType;
        this.objectType = objectType == null ? "" : objectType;
        this.objectId = objectId == null ? "" : objectId;
        this.objectName = objectName == null ? "" : objectName;
        this.title = title == null ? "" : title;
        this.description = description == null ? "" : description;
        this.xmlFile = xmlFile == null ? "" : xmlFile;
        this.xpath = xpath == null ? "" : xpath;
        this.propertyChanges = propertyChanges == null ? Collections.<BusinessPropertyChange>emptyList()
                : Collections.unmodifiableList(new ArrayList<BusinessPropertyChange>(propertyChanges));
        this.technicalDifferences = technicalDifferences == null ? Collections.<XmlDifference>emptyList()
                : Collections.unmodifiableList(new ArrayList<XmlDifference>(technicalDifferences));
    }

    public String getId() {
        return id;
    }

    public BusinessCategory getCategory() {
        return category;
    }

    public ChangeType getChangeType() {
        return changeType;
    }

    public String getObjectType() {
        return objectType;
    }

    public String getObjectId() {
        return objectId;
    }

    public String getObjectName() {
        return objectName;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getXmlFile() {
        return xmlFile;
    }

    public String getXpath() {
        return xpath;
    }

    public List<BusinessPropertyChange> getPropertyChanges() {
        return propertyChanges;
    }

    public List<XmlDifference> getTechnicalDifferences() {
        return technicalDifferences;
    }
}
