package com.agentinsight.taskcontext.service;

public class TaskContextAnalyzerException extends RuntimeException {
    private final String code;

    public TaskContextAnalyzerException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
