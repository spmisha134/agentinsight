package com.agentinsight.taskcontext.model;

public enum TaskType {
    FEATURE("feature"),
    BUG_FIX("bug_fix"),
    REFACTOR("refactor"),
    TEST_GENERATION("test_generation"),
    DOCUMENTATION("documentation"),
    ARCHITECTURE("architecture"),
    DEPENDENCY_CONFIGURATION("dependency_configuration"),
    MIGRATION("migration"),
    PERFORMANCE_OPTIMIZATION("performance_optimization"),
    CLEANUP("cleanup"),
    UNKNOWN("unknown");

    private final String value;

    TaskType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
