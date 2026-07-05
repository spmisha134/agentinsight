package com.agentinsight.taskcontext.repository;

import com.agentinsight.config.AgentInsightProperties;
import com.agentinsight.taskcontext.model.FeedbackType;
import com.agentinsight.taskcontext.model.RecommendationFeedback;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class RecommendationFeedbackRepository {
    private final AgentInsightProperties properties;

    public RecommendationFeedbackRepository(AgentInsightProperties properties) {
        this.properties = properties;
    }

    public void save(RecommendationFeedback feedback) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 INSERT INTO recommendation_feedback (
                   id, recommendation_id, repository_id, file_path, feedback_type, comment, created_at_ms
                 ) VALUES (?, ?, ?, ?, ?, ?, ?)
                 """)) {
            statement.setString(1, feedback.id());
            statement.setString(2, feedback.recommendationId());
            statement.setString(3, feedback.repositoryId());
            statement.setString(4, feedback.filePath());
            statement.setString(5, feedback.feedbackType().value());
            statement.setString(6, feedback.comment());
            statement.setLong(7, feedback.createdAtMs());
            statement.executeUpdate();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to save recommendation feedback", e);
        }
    }

    public List<RecommendationFeedback> findByRepositoryId(String repositoryId) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 SELECT id, recommendation_id, repository_id, file_path, feedback_type, comment, created_at_ms
                 FROM recommendation_feedback
                 WHERE repository_id IS ?
                 ORDER BY created_at_ms DESC
                 """)) {
            statement.setString(1, repositoryId);
            try (ResultSet rs = statement.executeQuery()) {
                List<RecommendationFeedback> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(toFeedback(rs));
                }
                return List.copyOf(rows);
            }
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<RecommendationFeedback> findByRecommendationId(String recommendationId) {
        try (Connection connection = connection();
             var statement = connection.prepareStatement("""
                 SELECT id, recommendation_id, repository_id, file_path, feedback_type, comment, created_at_ms
                 FROM recommendation_feedback
                 WHERE recommendation_id = ?
                 ORDER BY created_at_ms DESC
                 """)) {
            statement.setString(1, recommendationId);
            try (ResultSet rs = statement.executeQuery()) {
                List<RecommendationFeedback> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(toFeedback(rs));
                }
                return List.copyOf(rows);
            }
        } catch (Exception e) {
            return List.of();
        }
    }

    private RecommendationFeedback toFeedback(ResultSet rs) throws Exception {
        return new RecommendationFeedback(
            rs.getString("id"),
            rs.getString("recommendation_id"),
            rs.getString("repository_id"),
            rs.getString("file_path"),
            FeedbackType.fromValue(rs.getString("feedback_type")),
            rs.getString("comment"),
            rs.getLong("created_at_ms")
        );
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection("jdbc:sqlite:" + properties.databasePath());
    }
}
