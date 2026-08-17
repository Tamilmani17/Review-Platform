package com.newgen.tsqlanalyzer;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

public class TestRunner {
    public static void main(String[] args) {
        List<String> testClassNames = Arrays.asList(
            "com.newgen.tsqlanalyzer.rules.TsqlFunctionInvocationRuleTest",
            "com.newgen.tsqlanalyzer.rules.TsqlLexicalSyntaxRuleTest",
            "com.newgen.tsqlanalyzer.rules.TsqlControlFlowSyntaxRuleTest",
            "com.newgen.tsqlanalyzer.rules.TsqlDmlSyntaxRuleTest",
            "com.newgen.tsqlanalyzer.rules.TsqlDdlSyntaxRuleTest",
            "com.newgen.tsqlanalyzer.rules.TsqlProgrammabilitySyntaxRuleTest",
            "com.newgen.tsqlanalyzer.rules.TsqlAdvancedSyntaxRuleTest",
            "com.newgen.tsqlanalyzer.core.SqlAnalyzerEngineTest",
            "com.newgen.tsqlanalyzer.core.SqlMaskerTest",
            "com.newgen.tsqlanalyzer.core.QueryCostEstimatorTest",
            "com.newgen.tsqlanalyzer.core.GoBatchAnalysisTest",
            "com.newgen.tsqlanalyzer.rules.MissingNoLockRuleTest",
            "com.newgen.tsqlanalyzer.rules.NonSargablePredicateRuleTest",
            "com.newgen.tsqlanalyzer.rules.PrintStatementRuleTest",
            "com.newgen.tsqlanalyzer.rules.CommentLineRuleTest"
        );

        int total = 0;
        int passed = 0;
        int failed = 0;

        for (String className : testClassNames) {
            try {
                Class<?> testClass = Class.forName(className);
                System.out.println("Running " + testClass.getSimpleName() + "...");
                
                List<Method> beforeMethods = new java.util.ArrayList<>();
                for (Method bm : testClass.getDeclaredMethods()) {
                    if (bm.isAnnotationPresent(org.junit.jupiter.api.BeforeEach.class)) {
                        bm.setAccessible(true);
                        beforeMethods.add(bm);
                    }
                }

                for (Method m : testClass.getDeclaredMethods()) {
                    if (m.isAnnotationPresent(org.junit.jupiter.api.Test.class)) {
                        total++;
                        try {
                            java.lang.reflect.Constructor<?> ctor = testClass.getDeclaredConstructor();
                            ctor.setAccessible(true);
                            Object instance = ctor.newInstance();
                            for (Method bm : beforeMethods) {
                                bm.invoke(instance);
                            }
                            m.setAccessible(true);
                            m.invoke(instance);
                            passed++;
                            System.out.println("  [PASS] " + m.getName());
                        } catch (Throwable t) {
                            failed++;
                            Throwable cause = t.getCause() != null ? t.getCause() : t;
                            System.err.println("  [FAIL] " + m.getName() + ": " + cause.getMessage());
                            cause.printStackTrace(System.err);
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Error loading test class: " + className + " - " + e.getMessage());
                failed++;
            }
        }
        System.out.println("\n========================================");
        System.out.println("TEST RESULTS: Total " + total + " | Passed " + passed + " | Failed " + failed);
        System.out.println("========================================");
        if (failed > 0) System.exit(1);
    }
}
