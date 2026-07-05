package com.agentinsight.taskcontext.service;

import com.agentinsight.taskcontext.model.FeedbackType;
import com.agentinsight.taskcontext.model.FileRole;
import com.agentinsight.taskcontext.model.RecommendationFeedback;
import com.agentinsight.taskcontext.model.RecommendedFile;
import com.agentinsight.taskcontext.model.ScoreBreakdown;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class FileScoringService {
    public RecommendedFile score(CandidateFile candidate, List<String> keywords, List<RecommendationFeedback> feedback) {
        double lexical = lexicalScore(candidate.path(), keywords);
        double historical = Math.min(1.0, candidate.historicalSupportCount() / 5.0);
        double role = roleScore(candidate.role());
        double recency = candidate.lastSeenAtMs() <= 0 ? 0.0 : 0.15;
        double feedbackScore = feedbackScore(candidate.path(), feedback);
        double penalty = penalty(candidate);
        double finalScore = lexical + role + historical + recency + feedbackScore - penalty;
        finalScore = Math.max(0.0, Math.min(1.0, finalScore / 3.2));
        ScoreBreakdown breakdown = new ScoreBreakdown(
            round(lexical),
            round(historical),
            round(role),
            round(recency),
            round(feedbackScore),
            0.0,
            round(penalty),
            round(finalScore)
        );
        return new RecommendedFile(
            candidate.path(),
            candidate.role(),
            reason(candidate, lexical, historical, feedbackScore),
            round(finalScore),
            breakdown,
            candidate.estimatedTokens(),
            candidate.historicalSupportCount(),
            required(candidate.role(), finalScore)
        );
    }

    private double lexicalScore(String path, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return 0.0;
        }
        String normalized = path.toLowerCase(Locale.ROOT);
        long matches = keywords.stream().filter(normalized::contains).count();
        return Math.min(1.0, matches / Math.max(1.0, keywords.size() / 2.0));
    }

    private double roleScore(FileRole role) {
        return switch (role) {
            case INSTRUCTION -> 0.90;
            case DOCUMENTATION -> 0.80;
            case SOURCE -> 0.85;
            case TEST -> 0.75;
            case CONFIGURATION -> 0.45;
            case MIGRATION -> 0.55;
            case BUILD -> 0.25;
            case GENERATED -> 0.05;
            case UNKNOWN -> 0.20;
        };
    }

    private double feedbackScore(String path, List<RecommendationFeedback> feedback) {
        double score = 0.0;
        for (RecommendationFeedback item : feedback) {
            if (item.filePath() == null || !item.filePath().equals(path)) {
                continue;
            }
            if (item.feedbackType() == FeedbackType.USEFUL || item.feedbackType() == FeedbackType.MISSING_FILE) {
                score += 0.5;
            }
            if (item.feedbackType() == FeedbackType.NOT_USEFUL || item.feedbackType() == FeedbackType.INCORRECT_FILE) {
                score -= 0.7;
            }
        }
        return Math.max(-1.0, Math.min(1.0, score));
    }

    private double penalty(CandidateFile candidate) {
        double penalty = 0.0;
        if (candidate.role() == FileRole.GENERATED) {
            penalty += 1.0;
        }
        if (candidate.estimatedTokens() > 8_000) {
            penalty += 0.4;
        }
        return penalty;
    }

    private String reason(CandidateFile candidate, double lexical, double historical, double feedbackScore) {
        if (feedbackScore > 0) {
            return "Selected because prior feedback marked this path useful for this repository.";
        }
        if (historical > 0 && lexical > 0) {
            return "Selected because the path matches task keywords and appeared in similar historical context.";
        }
        if (lexical > 0) {
            return "Selected because the file path matches task keywords.";
        }
        if (historical > 0) {
            return "Selected because historical sessions used this path.";
        }
        return "Selected because its file role is useful for this task context.";
    }

    private boolean required(FileRole role, double score) {
        return role == FileRole.INSTRUCTION || score >= 0.45;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
