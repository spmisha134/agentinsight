package com.agentinsight.taskcontext.model;

public enum FeedbackType {
    USEFUL("useful"),
    NOT_USEFUL("not_useful"),
    MISSING_FILE("missing_file"),
    INCORRECT_FILE("incorrect_file"),
    PROMPT_TOO_BROAD("prompt_too_broad"),
    PROMPT_TOO_NARROW("prompt_too_narrow");

    private final String value;

    FeedbackType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static FeedbackType fromValue(String value) {
        for (FeedbackType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown feedback type: " + value);
    }
}
