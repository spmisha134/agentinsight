package com.agentinsight.taskcontext.repository;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.DomainCandidate;
import com.agentinsight.taskcontext.model.TaskClassification;
import com.agentinsight.taskcontext.model.TaskType;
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
public class TaskClassificationRepository {
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};
    private static final TypeReference<List<DomainCandidate>> DOMAIN_LIST = new TypeReference<>() {};

    private final AgentInsightProperties properties;
    private final ObjectMapper objectMapper;

    @Autowired
    public TaskClassificationRepository(AgentInsightProperties properties) {
        this(properties, new ObjectMapper());
    }

    TaskClassificationRepository(AgentInsightProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public void save(TaskClassification classification) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 INSERT INTO task_classifications (
                   id, repository_id, raw_task, task_type, task_type_confidence,
                   domain_candidates_json, extracted_keywords_json, created_at_ms
                 ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                 """)) {
            statement.setString(1, classification.id());
            statement.setString(2, classification.repositoryId());
            statement.setString(3, classification.rawTask());
            statement.setString(4, classification.taskType().value());
            statement.setDouble(5, classification.taskTypeConfidence());
            statement.setString(6, objectMapper.writeValueAsString(classification.domainCandidates()));
            statement.setString(7, objectMapper.writeValueAsString(classification.extractedKeywords()));
            statement.setLong(8, classification.createdAtMs());
            statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to save task classification", e);
        }
    }

    public Optional<TaskClassification> findById(String id) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 SELECT id, repository_id, raw_task, task_type, task_type_confidence,
                        domain_candidates_json, extracted_keywords_json, created_at_ms
                 FROM task_classifications
                 WHERE id = ?
                 """)) {
            statement.setString(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(toClassification(rs)) : Optional.empty();
            }
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public int count() {
        try (Connection connection = connection();
             var statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM task_classifications")) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private TaskClassification toClassification(ResultSet rs) throws Exception {
        return new TaskClassification(
            rs.getString("id"),
            rs.getString("repository_id"),
            rs.getString("raw_task"),
            taskType(rs.getString("task_type")),
            rs.getDouble("task_type_confidence"),
            objectMapper.readValue(rs.getString("domain_candidates_json"), DOMAIN_LIST),
            objectMapper.readValue(rs.getString("extracted_keywords_json"), STRING_LIST),
            rs.getLong("created_at_ms")
        );
    }

    private TaskType taskType(String value) {
        for (TaskType taskType : TaskType.values()) {
            if (taskType.value().equals(value)) {
                return taskType;
            }
        }
        return TaskType.UNKNOWN;
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection("jdbc:sqlite:" + properties.databasePath());
    }
}
