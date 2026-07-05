package com.agentinsight.taskcontext.repository;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.FileInteraction;
import com.agentinsight.taskcontext.model.SessionContextUsage;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class SessionContextUsageRepository {
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};
    private static final TypeReference<List<FileInteraction>> FILE_INTERACTION_LIST = new TypeReference<>() {};

    private final AgentInsightProperties properties;
    private final ObjectMapper objectMapper;

    @Autowired
    public SessionContextUsageRepository(AgentInsightProperties properties) {
        this(properties, new ObjectMapper());
    }

    SessionContextUsageRepository(AgentInsightProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public void save(SessionContextUsage usage) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 INSERT INTO session_context_usage (
                   id, session_id, repository_id, provider_name, model_name, task_type, prompt,
                   prompt_keywords_json, files_read_json, files_modified_json, files_searched_json,
                   commands_json, total_input_tokens, total_output_tokens, cached_tokens,
                   estimated_cost, outcome, source_created_at_ms, source_updated_at_ms,
                   created_at_ms, updated_at_ms
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                 ON CONFLICT(session_id) DO UPDATE SET
                   repository_id = excluded.repository_id,
                   provider_name = excluded.provider_name,
                   model_name = excluded.model_name,
                   task_type = excluded.task_type,
                   prompt = excluded.prompt,
                   prompt_keywords_json = excluded.prompt_keywords_json,
                   files_read_json = excluded.files_read_json,
                   files_modified_json = excluded.files_modified_json,
                   files_searched_json = excluded.files_searched_json,
                   commands_json = excluded.commands_json,
                   total_input_tokens = excluded.total_input_tokens,
                   total_output_tokens = excluded.total_output_tokens,
                   cached_tokens = excluded.cached_tokens,
                   estimated_cost = excluded.estimated_cost,
                   outcome = excluded.outcome,
                   source_created_at_ms = excluded.source_created_at_ms,
                   source_updated_at_ms = excluded.source_updated_at_ms,
                   updated_at_ms = excluded.updated_at_ms
                 """)) {
            statement.setString(1, usage.id());
            statement.setString(2, usage.sessionId());
            statement.setString(3, usage.repositoryId());
            statement.setString(4, usage.providerName());
            statement.setString(5, usage.modelName());
            statement.setString(6, usage.taskType());
            statement.setString(7, usage.prompt());
            statement.setString(8, json(usage.promptKeywords()));
            statement.setString(9, json(usage.filesRead()));
            statement.setString(10, json(usage.filesModified()));
            statement.setString(11, json(usage.filesSearched()));
            statement.setString(12, json(usage.commands()));
            statement.setLong(13, usage.totalInputTokens());
            statement.setLong(14, usage.totalOutputTokens());
            statement.setLong(15, usage.cachedTokens());
            if (usage.estimatedCost() == null) {
                statement.setObject(16, null);
            } else {
                statement.setBigDecimal(16, usage.estimatedCost());
            }
            statement.setString(17, usage.outcome());
            statement.setLong(18, usage.sourceCreatedAtMs());
            statement.setLong(19, usage.sourceUpdatedAtMs());
            statement.setLong(20, usage.createdAtMs());
            statement.setLong(21, usage.updatedAtMs());
            statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to save session context usage", e);
        }
    }

    public boolean existsBySessionId(String sessionId) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("SELECT 1 FROM session_context_usage WHERE session_id = ?")) {
            statement.setString(1, sessionId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            return false;
        }
    }

    public Optional<SessionContextUsage> findBySessionId(String sessionId) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 SELECT id, session_id, repository_id, provider_name, model_name, task_type, prompt,
                        prompt_keywords_json, files_read_json, files_modified_json, files_searched_json,
                        commands_json, total_input_tokens, total_output_tokens, cached_tokens,
                        estimated_cost, outcome, source_created_at_ms, source_updated_at_ms,
                        created_at_ms, updated_at_ms
                 FROM session_context_usage
                 WHERE session_id = ?
                 """)) {
            statement.setString(1, sessionId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(toUsage(rs)) : Optional.empty();
            }
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public List<SessionContextUsage> findByRepositoryId(String repositoryId, int limit) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 SELECT id, session_id, repository_id, provider_name, model_name, task_type, prompt,
                        prompt_keywords_json, files_read_json, files_modified_json, files_searched_json,
                        commands_json, total_input_tokens, total_output_tokens, cached_tokens,
                        estimated_cost, outcome, source_created_at_ms, source_updated_at_ms,
                        created_at_ms, updated_at_ms
                 FROM session_context_usage
                 WHERE repository_id = ?
                 ORDER BY source_updated_at_ms DESC
                 LIMIT ?
                 """)) {
            statement.setString(1, repositoryId);
            statement.setInt(2, Math.max(1, limit));
            try (ResultSet rs = statement.executeQuery()) {
                java.util.ArrayList<SessionContextUsage> rows = new java.util.ArrayList<>();
                while (rs.next()) {
                    rows.add(toUsage(rs));
                }
                return List.copyOf(rows);
            }
        } catch (Exception e) {
            return List.of();
        }
    }

    public int count() {
        try (Connection connection = connection();
             var statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM session_context_usage")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private SessionContextUsage toUsage(ResultSet rs) throws Exception {
        BigDecimal estimatedCost = rs.getBigDecimal("estimated_cost");
        return new SessionContextUsage(
            rs.getString("id"),
            rs.getString("session_id"),
            rs.getString("repository_id"),
            rs.getString("provider_name"),
            rs.getString("model_name"),
            rs.getString("task_type"),
            rs.getString("prompt"),
            strings(rs.getString("prompt_keywords_json")),
            interactions(rs.getString("files_read_json")),
            interactions(rs.getString("files_modified_json")),
            interactions(rs.getString("files_searched_json")),
            strings(rs.getString("commands_json")),
            rs.getLong("total_input_tokens"),
            rs.getLong("total_output_tokens"),
            rs.getLong("cached_tokens"),
            estimatedCost,
            rs.getString("outcome"),
            rs.getLong("source_created_at_ms"),
            rs.getLong("source_updated_at_ms"),
            rs.getLong("created_at_ms"),
            rs.getLong("updated_at_ms")
        );
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value == null ? List.of() : value);
    }

    private List<String> strings(String json) throws Exception {
        return json == null || json.isBlank() ? List.of() : objectMapper.readValue(json, STRING_LIST);
    }

    private List<FileInteraction> interactions(String json) throws Exception {
        return json == null || json.isBlank() ? List.of() : objectMapper.readValue(json, FILE_INTERACTION_LIST);
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection("jdbc:sqlite:" + properties.databasePath());
    }
}
