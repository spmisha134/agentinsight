package com.agentinsight.taskcontext.model;

public enum FileRole {
    INSTRUCTION("instruction"),
    DOCUMENTATION("documentation"),
    SOURCE("source"),
    TEST("test"),
    CONFIGURATION("configuration"),
    MIGRATION("migration"),
    BUILD("build"),
    GENERATED("generated"),
    UNKNOWN("unknown");

    private final String value;

    FileRole(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
