package com.agentinsight.contextrecommendation.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ContextRecommendationProfileLoader {
    private final ObjectMapper objectMapper;
    private final ClassLoader classLoader;

    public ContextRecommendationProfileLoader() {
        this(new ObjectMapper(new YAMLFactory()), ContextRecommendationProfileLoader.class.getClassLoader());
    }

    ContextRecommendationProfileLoader(ObjectMapper objectMapper, ClassLoader classLoader) {
        this.objectMapper = objectMapper;
        this.classLoader = classLoader;
    }

    public ContextRecommendationProfile load(List<String> profileNames) {
        Set<String> ignoredPathSegments = new LinkedHashSet<>();
        List<ContextRecommendationProfile.ClassificationRule> classificationRules = new ArrayList<>();
        Set<String> architectureCandidatePatterns = new LinkedHashSet<>();

        for (String profileName : profileNames) {
            ContextRecommendationProfile profile = loadProfile(profileName);
            ignoredPathSegments.addAll(profile.ignoredPathSegments());
            classificationRules.addAll(profile.classificationRules());
            architectureCandidatePatterns.addAll(profile.architectureCandidatePatterns());
        }

        return new ContextRecommendationProfile(
            List.copyOf(ignoredPathSegments),
            List.copyOf(classificationRules),
            List.copyOf(architectureCandidatePatterns)
        );
    }

    private ContextRecommendationProfile loadProfile(String profileName) {
        String resourcePath = "context-recommendations/profiles/" + profileName + ".yml";
        try (InputStream input = classLoader.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalStateException("Context recommendation profile not found: " + resourcePath);
            }
            ContextRecommendationProfile profile = objectMapper.readValue(input, ContextRecommendationProfile.class);
            return profile == null ? ContextRecommendationProfile.empty() : profile;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load context recommendation profile: " + resourcePath, e);
        }
    }
}
