package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KeywordExtractorTest {
    private final KeywordExtractor extractor = new KeywordExtractor();

    @Test
    void extractsUsefulKeywordsFromShortPrompt() {
        assertThat(extractor.extract("Add expiry tracking to SmartFreezer"))
            .containsExactly("add", "expiry", "track", "smart", "freezer");
    }
}
