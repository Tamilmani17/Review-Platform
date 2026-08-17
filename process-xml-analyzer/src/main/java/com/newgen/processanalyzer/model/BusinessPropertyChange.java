package com.newgen.processanalyzer.model;

import java.io.Serializable;

public final class BusinessPropertyChange implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String propertyName;
    private final String beforeValue;
    private final String afterValue;

    public BusinessPropertyChange(String propertyName, String beforeValue, String afterValue) {
        this.propertyName = propertyName == null ? "" : propertyName;
        this.beforeValue = beforeValue;
        this.afterValue = afterValue;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public String getBeforeValue() {
        return beforeValue;
    }

    public String getAfterValue() {
        return afterValue;
    }

    @Override
    public String toString() {
        return propertyName + " [" + (beforeValue == null ? "None" : beforeValue) + " -> "
                + (afterValue == null ? "None" : afterValue) + "]";
    }
}
