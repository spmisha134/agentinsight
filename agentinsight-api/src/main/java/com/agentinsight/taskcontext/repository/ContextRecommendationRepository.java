package com.agentinsight.taskcontext.repository;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.AvoidedPath;
import com.agentinsight.taskcontext.model.ContextRecommendation;
import com.agentinsight.taskcontext.model.OptimizedPrompt;
import com.agentinsight.taskcontext.model.RecommendedFile;
import com.agentinsight.taskcontext.model.TaskClassification;
import com.agentinsight.taskcontext.model.TokenEstimate;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class ContextRecommendationRepository {
    private static final TypeReference<List<RecommendedFile>> RECOMMENDED_LIST = new TypeReference<>() {};
    private static final TypeReference<List<AvoidedPath>> AVOIDED_LIST = new TypeReference<>() {};

    private final AgentInsightProperties properties;
    private final ObjectMapper objectMapper;

    @Autowired
    public ContextRecommendationRepository(AgentInsightProperties properties) {
        this(properties, new ObjectMapper());
    }

    ContextRecommendationRepository(AgentInsightProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public void save(ContextRecommendation recommendation) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 INSERT INTO context_recommendations (
                   id, repository_id, task, classification_json, recommended_files_json,
                   avoided_paths_json, optimized_prompt_json, token_estimate_json, created_at_ms
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                 """)) {
            statement.setString(1, recommendation.id());
            statement.setString(2, recommendation.repositoryId());
            statement.setString(3, recommendation.task());
            statement.setString(4, objectMapper.writeValueAsString(recommendation.classification()));
            statement.setString(5, objectMapper.writeValueAsString(recommendation.recommendedFiles()));
            statement.setString(6, objectMapper.writeValueAsString(recommendation.avoidedPaths()));
            statement.setString(7, objectMapper.writeValueAsString(recommendation.optimizedPrompt()));
            statement.setString(8, objectMapper.writeValueAsString(recommendation.tokenEstimate()));
            statement.setLong(9, recommendation.createdAtMs());
            statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to save task context recommendation", e);
        }
    }

    public Optional<ContextRecommendation> findById(String id) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 SELECT id, repository_id, task, classification_json, recommended_files_json,
                        avoided_paths_json, optimized_prompt_json, token_estimate_json, created_at_ms
                 FROM context_recommendations
                 WHERE id = ?
                 """)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(toRecommendation(rs)) : Optional.empty();
            }
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private ContextRecommendation toRecommendation(ResultSet rs) throws Exception {
        return new ContextRecommendation(
            rs.getString("id"),
            rs.getString("repository_id"),
            rs.getString("task"),
            objectMapper.readValue(rs.getString("classification_json"), TaskClassification.class),
            objectMapper.readValue(rs.getString("recommended_files_json"), RECOMMENDED_LIST),
            objectMapper.readValue(rs.getString("avoided_paths_json"), AVOIDED_LIST),
            objectMapper.readValue(rs.getString("optimized_prompt_json"), OptimizedPrompt.class),
            objectMapper.readValue(rs.getString("token_estimate_json"), TokenEstimate.class),
            rs.getLong("created_at_ms")
        );
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection("jdbc:sqlite:" + properties.databasePath());
    }
}
