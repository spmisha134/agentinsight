package com.agentinsight.promptoptimization.repository;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.contextrecommendation.model.RecommendationMode;
import com.agentinsight.promptoptimization.model.PromptHistoryItem;
import com.agentinsight.promptoptimization.model.PromptOptimizationResponse;
import com.agentinsight.promptoptimization.model.PromptOptimizationRequest;
import com.agentinsight.promptoptimization.model.PromptSizeMode;
import com.agentinsight.promptoptimization.model.TargetAgent;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class PromptHistoryRepository {
    private final AgentInsightProperties properties;
    private final Clock clock;

    @Autowired
    public PromptHistoryRepository(AgentInsightProperties properties) {
        this(properties, Clock.systemUTC());
    }

    PromptHistoryRepository(AgentInsightProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public PromptHistoryItem save(PromptOptimizationRequest request, PromptOptimizationResponse response) {
        String id = UUID.randomUUID().toString();
        long now = clock.millis();
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 INSERT INTO prompt_optimization_history (
                   id, repository_id, task, spec_path, target_agent, size_mode, prompt_text,
                   used_context_recommendations, context_recommendation_mode, estimated_token_reduction,
                   metadata_json, created_at_ms
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                 """)) {
            statement.setString(1, id);
            statement.setString(2, request.repositoryId());
            statement.setString(3, blankToDefault(request.task(), ""));
            statement.setString(4, request.specPath());
            statement.setString(5, response.targetAgent().name());
            statement.setString(6, response.sizeMode().name());
            statement.setString(7, response.prompt());
            statement.setInt(8, response.usedContextRecommendations() ? 1 : 0);
            statement.setString(9, response.contextRecommendationMode() == null ? null : response.contextRecommendationMode().name());
            statement.setInt(10, response.estimatedTokenReduction());
            statement.setString(11, "{}");
            statement.setLong(12, now);
            statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to save prompt optimization history", e);
        }
        return new PromptHistoryItem(
            id,
            request.repositoryId(),
            blankToDefault(request.task(), ""),
            request.specPath(),
            response.targetAgent(),
            response.sizeMode(),
            response.prompt(),
            response.usedContextRecommendations(),
            response.contextRecommendationMode(),
            response.estimatedTokenReduction(),
            now
        );
    }

    public List<PromptHistoryItem> findAll() {
        try (Connection connection = connection();
             var statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("""
                 SELECT id, repository_id, task, spec_path, target_agent, size_mode, prompt_text,
                        used_context_recommendations, context_recommendation_mode, estimated_token_reduction,
                        created_at_ms
                 FROM prompt_optimization_history
                 ORDER BY created_at_ms DESC
                 LIMIT 100
                 """)) {
            java.util.ArrayList<PromptHistoryItem> items = new java.util.ArrayList<>();
            while (rs.next()) {
                items.add(toItem(rs));
            }
            return List.copyOf(items);
        } catch (Exception e) {
            return List.of();
        }
    }

    public Optional<PromptHistoryItem> findById(String id) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 SELECT id, repository_id, task, spec_path, target_agent, size_mode, prompt_text,
                        used_context_recommendations, context_recommendation_mode, estimated_token_reduction,
                        created_at_ms
                 FROM prompt_optimization_history
                 WHERE id = ?
                 """)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(toItem(rs)) : Optional.empty();
            }
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public void delete(String id) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("DELETE FROM prompt_optimization_history WHERE id = ?")) {
            statement.setString(1, id);
            statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to delete prompt optimization history", e);
        }
    }

    private PromptHistoryItem toItem(ResultSet rs) throws Exception {
        String mode = rs.getString("context_recommendation_mode");
        return new PromptHistoryItem(
            rs.getString("id"),
            rs.getString("repository_id"),
            rs.getString("task"),
            rs.getString("spec_path"),
            TargetAgent.valueOf(rs.getString("target_agent")),
            PromptSizeMode.valueOf(rs.getString("size_mode")),
            rs.getString("prompt_text"),
            rs.getInt("used_context_recommendations") == 1,
            mode == null ? null : RecommendationMode.valueOf(mode),
            rs.getInt("estimated_token_reduction"),
            rs.getLong("created_at_ms")
        );
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection("jdbc:sqlite:" + properties.databasePath());
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
