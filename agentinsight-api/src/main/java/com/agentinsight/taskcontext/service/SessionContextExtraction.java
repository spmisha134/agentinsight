package com.agentinsight.taskcontext.service;

import com.agentinsight.session.model.TokenUsage;
import com.agentinsight.taskcontext.model.FileInteraction;
import java.util.List;

public record SessionContextExtraction(
    String prompt,
    List<String> promptKeywords,
    List<FileInteraction> filesRead,
    List<FileInteraction> filesModified,
    List<FileInteraction> filesSearched,
    List<String> commands,
    TokenUsage tokenUsage,
    String outcome
) {}
