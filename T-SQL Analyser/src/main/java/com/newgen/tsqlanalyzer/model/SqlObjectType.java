package com.newgen.tsqlanalyzer.model;

/** The primary SQL Server object or script category detected in a batch. */
public enum SqlObjectType {
	PROCEDURE, FUNCTION, TRIGGER, VIEW, TABLE, INDEX, SCHEMA, DDL, DML, SCRIPT, MIXED
}
