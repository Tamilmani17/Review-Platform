package com.newgen.processanalyzer.model;

public enum BusinessCategory {
    WORKSTEP("Workstep", "Worksteps"),
    DECISION("Decision", "Decisions"),
    ROUTING_LINK("Routing Connection", "Routing Connections"),
    FORM("Form", "Forms"),
    FORM_FIELD("Form Field", "Form Fields"),
    EXT_TABLE("EXT Table", "EXT Tables"),
    EXT_TABLE_COLUMN("EXT Table Column", "EXT Table Columns"),
    COMPLEX_VARIABLE("Complex Variable", "Complex Variables"),
    QUEUE_VARIABLE("Queue Variable", "Queue Variables"),
    DOCUMENT("Document", "Documents"),
    RIGHTS("Rights & Permissions", "Rights & Permissions"),
    FORM_FIELD_MAPPING("Form Field Mapping", "Form Field Mappings"),
    OTHER("Other Configuration", "Other Configurations");

    private final String displayName;
    private final String pluralName;

    BusinessCategory(String displayName, String pluralName) {
        this.displayName = displayName;
        this.pluralName = pluralName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPluralName() {
        return pluralName;
    }
}
