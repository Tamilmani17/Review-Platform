package com.newgen.tsqlanalyzer.core;

import java.util.regex.Pattern;

import com.newgen.tsqlanalyzer.model.SqlObjectType;

/** Classifies the primary object declared or statement executed by one SQL batch. */
public final class SqlObjectClassifier {

	private static final Pattern PROCEDURE = Pattern.compile("(?is)\\b(?:CREATE(?:\\s+OR\\s+ALTER)?|ALTER)\\s+(?:PROC|PROCEDURE)\\b");
	private static final Pattern FUNCTION = Pattern.compile("(?is)\\b(?:CREATE(?:\\s+OR\\s+ALTER)?|ALTER)\\s+FUNCTION\\b");
	private static final Pattern TRIGGER = Pattern.compile("(?is)\\b(?:CREATE(?:\\s+OR\\s+ALTER)?|ALTER)\\s+TRIGGER\\b");
	private static final Pattern VIEW = Pattern.compile("(?is)\\b(?:CREATE(?:\\s+OR\\s+ALTER)?|ALTER)\\s+VIEW\\b");
	private static final Pattern TABLE = Pattern.compile("(?is)\\b(?:CREATE|ALTER|DROP|TRUNCATE)\\s+TABLE\\b");
	private static final Pattern INDEX = Pattern.compile("(?is)\\b(?:CREATE|ALTER|DROP)\\s+(?:UNIQUE\\s+)?INDEX\\b");
	private static final Pattern SCHEMA = Pattern.compile("(?is)\\b(?:CREATE|ALTER|DROP)\\s+SCHEMA\\b");
	private static final Pattern DDL = Pattern.compile("(?is)\\b(?:CREATE|ALTER|DROP)\\s+(?:DATABASE|TYPE|SEQUENCE|SYNONYM|USER|ROLE|ASSEMBLY|PARTITION)\\b");
	private static final Pattern DML = Pattern.compile("(?is)\\b(?:SELECT|INSERT|UPDATE|DELETE|MERGE)\\b");

	public SqlObjectType classify(String sql) {
		String code = SqlMasker.mask(sql).getCodeOnly();
		if (PROCEDURE.matcher(code).find()) return SqlObjectType.PROCEDURE;
		if (FUNCTION.matcher(code).find()) return SqlObjectType.FUNCTION;
		if (TRIGGER.matcher(code).find()) return SqlObjectType.TRIGGER;
		if (VIEW.matcher(code).find()) return SqlObjectType.VIEW;
		if (TABLE.matcher(code).find()) return SqlObjectType.TABLE;
		if (INDEX.matcher(code).find()) return SqlObjectType.INDEX;
		if (SCHEMA.matcher(code).find()) return SqlObjectType.SCHEMA;
		if (DDL.matcher(code).find()) return SqlObjectType.DDL;
		if (DML.matcher(code).find()) return SqlObjectType.DML;
		return SqlObjectType.SCRIPT;
	}
}
