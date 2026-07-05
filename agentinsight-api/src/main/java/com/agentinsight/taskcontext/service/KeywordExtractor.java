package com.agentinsight.taskcontext.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class KeywordExtractor {
    private static final Set<String> STOP_WORDS = Set.of(
        "the", "and", "for", "with", "from", "this", "that", "into", "onto", "when",
        "then", "than", "make", "able", "should", "would", "could", "need", "needs",
        "please", "using", "about", "after", "before", "have", "has", "had"
    );

    public List<String> extract(String task) {
        if (task == null || task.isBlank()) {
            return List.of();
        }
        String normalized = splitCamelCase(task)
            .replace('-', ' ')
            .replace('_', ' ')
            .toLowerCase(Locale.ROOT);
        LinkedHashSet<String> keywords = new LinkedHashSet<>();
        for (String token : normalized.split("[^a-z0-9]+")) {
            String stemmed = stem(token);
            if (stemmed.length() >= 3 && !STOP_WORDS.contains(stemmed)) {
                keywords.add(stemmed);
            }
        }
        return List.copyOf(keywords);
    }

    private String splitCamelCase(String value) {
        return value.replaceAll("([a-z])([A-Z])", "$1 $2");
    }

    private String stem(String token) {
        if (token.length() > 5 && token.endsWith("ing")) {
            return token.substring(0, token.length() - 3);
        }
        if (token.length() > 4 && token.endsWith("ed")) {
            return token.substring(0, token.length() - 2);
        }
        if (token.length() > 4 && token.endsWith("s")) {
            return token.substring(0, token.length() - 1);
        }
        return token;
    }
}
