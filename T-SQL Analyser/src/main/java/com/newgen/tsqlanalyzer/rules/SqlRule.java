package com.newgen.tsqlanalyzer.rules;

import com.newgen.tsqlanalyzer.core.AnalysisContext;
import com.newgen.tsqlanalyzer.model.RuleDescriptor;
import com.newgen.tsqlanalyzer.model.SqlIssue;

import java.util.List;

public interface SqlRule {

    RuleDescriptor descriptor();

    default List<RuleDescriptor> descriptors() {
        return java.util.Collections.singletonList(descriptor());
    }

    List<SqlIssue> inspect(AnalysisContext context);
}
