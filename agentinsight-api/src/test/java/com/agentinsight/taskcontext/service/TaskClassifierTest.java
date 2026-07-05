package com.agentinsight.taskcontext.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentinsight.taskcontext.model.TaskType;
import org.junit.jupiter.api.Test;

class TaskClassifierTest {
    private final TaskClassifier classifier = new TaskClassifier();

    @Test
    void classifiesCommonTaskTypes() {
        assertThat(classifier.classify("Add expiry tracking").taskType()).isEqualTo(TaskType.FEATURE);
        assertThat(classifier.classify("Fix failing login test").taskType()).isEqualTo(TaskType.BUG_FIX);
        assertThat(classifier.classify("Refactor loyalty service").taskType()).isEqualTo(TaskType.REFACTOR);
        assertThat(classifier.classify("Add integration tests for order API").taskType()).isEqualTo(TaskType.TEST_GENERATION);
        assertThat(classifier.classify("Migrate gateway from Node to JVM").taskType()).isEqualTo(TaskType.MIGRATION);
        assertThat(classifier.classify("Optimize Kafka Streams topology").taskType()).isEqualTo(TaskType.PERFORMANCE_OPTIMIZATION);
        assertThat(classifier.classify("Document provider setup").taskType()).isEqualTo(TaskType.DOCUMENTATION);
        assertThat(classifier.classify("Design repository analyzer architecture").taskType()).isEqualTo(TaskType.ARCHITECTURE);
        assertThat(classifier.classify("Update Gradle configuration").taskType()).isEqualTo(TaskType.DEPENDENCY_CONFIGURATION);
        assertThat(classifier.classify("Remove unused imports").taskType()).isEqualTo(TaskType.CLEANUP);
    }

    @Test
    void returnsUnknownForAmbiguousInputWithoutRuleMatches() {
        var result = classifier.classify("Investigate SmartFreezer behavior");

        assertThat(result.taskType()).isEqualTo(TaskType.UNKNOWN);
        assertThat(result.confidence()).isGreaterThan(0);
    }
}
