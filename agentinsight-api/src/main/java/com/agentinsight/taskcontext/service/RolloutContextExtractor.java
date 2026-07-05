package com.agentinsight.taskcontext.service;

import com.agentinsight.session.model.TokenUsage;
import com.agentinsight.taskcontext.model.FileInteraction;
import com.agentinsight.taskcontext.model.FileInteractionAction;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class RolloutContextExtractor {
    private static final Pattern FILE_PATH = Pattern.compile("(?<![A-Za-z0-9_.-])(?:\\.\\./)?(?:[A-Za-z0-9_.-]+/)+(?:[A-Za-z0-9_.-]+)\\b|\\b[A-Za-z0-9_.-]+\\.(?:java|kt|ts|tsx|js|jsx|py|md|yml|yaml|json|sql|gradle|xml|properties)\\b");
    private static final Pattern PATCH_FILE = Pattern.compile("^(?:\\+\\+\\+|---)\\s+(?:a/|b/)?([^\\s]+)|^\\*\\*\\*\\s+(?:Add|Update|Delete) File:\\s+(.+)$");
    private static final int MAX_COMMAND_LENGTH = 240;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public SessionContextExtraction extract(String rolloutPath) {
        if (rolloutPath == null || rolloutPath.isBlank()) {
            return empty();
        }
        Path path;
        try {
            path = Path.of(rolloutPath);
        } catch (Exception e) {
            return empty();
        }
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            return empty();
        }

        Map<String, MutableInteraction> read = new LinkedHashMap<>();
        Map<String, MutableInteraction> modified = new LinkedHashMap<>();
        Map<String, MutableInteraction> searched = new LinkedHashMap<>();
        LinkedHashSet<String> commands = new LinkedHashSet<>();
        String prompt = "";
        TokenUsage tokenUsage = null;
        boolean failed = false;

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    JsonNode root = objectMapper.readTree(line);
                    JsonNode payload = root.path("payload");
                    long eventTime = eventTimeMs(root, payload).orElse((long) lineNumber);
                    String role = role(root, payload);
                    String text = text(root, payload).orElse("");
                    if (prompt.isBlank() && "user".equals(role) && !text.isBlank()) {
                        prompt = text;
                    }
                    TokenUsage usage = tokenUsage(root).orElse(null);
                    if (usage != null) {
                        tokenUsage = usage;
                    }
                    String command = command(root, payload).orElse("");
                    if (!command.isBlank()) {
                        commands.add(commandPreview(command));
                        ActionTarget target = actionMapTarget(command, read, searched, modified);
                        for (String filePath : filePaths(command)) {
                            add(target, filePath, eventTime);
                        }
                    }
                    if (!text.isBlank()) {
                        ActionTarget target = actionMapTarget(toolName(root, payload) + " " + firstText(root, "type", "event_type").orElse(""), read, searched, modified);
                        for (String filePath : filePaths(text)) {
                            add(target, filePath, eventTime);
                        }
                    }
                    if (isFailure(root, payload)) {
                        failed = true;
                    }
                } catch (Exception ignored) {
                    // Corrupt rollout lines are ignored so a single malformed event cannot stop indexing.
                }
            }
        } catch (Exception e) {
            return new SessionContextExtraction(prompt, keywords(prompt), toList(read), toList(modified), toList(searched), List.copyOf(commands), tokenUsage, failed ? "failed" : "unknown");
        }

        return new SessionContextExtraction(
            prompt,
            keywords(prompt),
            toList(read),
            toList(modified),
            toList(searched),
            List.copyOf(commands),
            tokenUsage,
            failed ? "failed" : "unknown"
        );
    }

    private void add(ActionTarget target, String filePath, long eventTime) {
        target.map.compute(filePath, (path, existing) -> {
            if (existing == null) {
                return new MutableInteraction(path, target.action, 1, eventTime, eventTime);
            }
            existing.count++;
            existing.firstSeenAt = Math.min(existing.firstSeenAt, eventTime);
            existing.lastSeenAt = Math.max(existing.lastSeenAt, eventTime);
            return existing;
        });
    }

    private ActionTarget actionMapTarget(String source, Map<String, MutableInteraction> read, Map<String, MutableInteraction> searched, Map<String, MutableInteraction> modified) {
        String lower = source.toLowerCase(Locale.ROOT);
        if (lower.contains("apply_patch") || lower.contains("write") || lower.contains("edit") || lower.contains("create") || lower.contains("delete") || lower.contains("mv ")) {
            return new ActionTarget(FileInteractionAction.MODIFY, modified);
        }
        if (lower.contains("rg ") || lower.contains("grep") || lower.contains("search") || lower.contains("find ")) {
            return new ActionTarget(FileInteractionAction.SEARCH, searched);
        }
        return new ActionTarget(FileInteractionAction.READ, read);
    }

    private List<String> filePaths(String value) {
        LinkedHashSet<String> paths = new LinkedHashSet<>();
        Matcher matcher = FILE_PATH.matcher(value);
        while (matcher.find()) {
            String path = normalizePath(matcher.group());
            if (!path.isBlank() && !ignoredPath(path)) {
                paths.add(path);
            }
        }
        for (String line : value.split("\\R")) {
            Matcher patchMatcher = PATCH_FILE.matcher(line.trim());
            if (patchMatcher.find()) {
                String path = patchMatcher.group(1) == null ? patchMatcher.group(2) : patchMatcher.group(1);
                path = normalizePath(path);
                if (!path.isBlank() && !"/dev/null".equals(path) && !ignoredPath(path)) {
                    paths.add(path);
                }
            }
        }
        return List.copyOf(paths);
    }

    private Optional<TokenUsage> tokenUsage(JsonNode root) {
        JsonNode info = root.path("payload").path("info").path("total_token_usage");
        if (info.isMissingNode() || info.isNull()) {
            info = root.path("payload").path("total_token_usage");
        }
        if (info.isMissingNode() || info.isNull()) {
            info = root.path("total_token_usage");
        }
        if (info.isMissingNode() || info.isNull()) {
            return Optional.empty();
        }
        long input = info.path("input_tokens").asLong(0);
        long cached = info.path("cached_input_tokens").asLong(0);
        long output = info.path("output_tokens").asLong(0);
        long reasoning = info.path("reasoning_output_tokens").asLong(0);
        long total = info.path("total_tokens").asLong(input + output + reasoning);
        return Optional.of(new TokenUsage(input, cached, output, reasoning, total));
    }

    private Optional<String> text(JsonNode root, JsonNode payload) {
        List<String> values = new ArrayList<>();
        collectText(payload, values);
        if (values.isEmpty()) {
            collectText(root.path("message"), values);
        }
        if (values.isEmpty()) {
            collectText(root.path("item"), values);
        }
        String joined = String.join(" ", values).replaceAll("\\s+", " ").trim();
        return joined.isBlank() ? Optional.empty() : Optional.of(joined);
    }

    private void collectText(JsonNode node, List<String> values) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return;
        }
        if (node.isTextual()) {
            values.add(node.asText());
            return;
        }
        if (node.isArray()) {
            node.forEach(child -> collectText(child, values));
            return;
        }
        if (!node.isObject()) {
            return;
        }
        for (String field : List.of("content", "text", "message", "arguments", "input", "path", "file_path", "result_preview", "output", "error")) {
            collectText(node.path(field), values);
        }
    }

    private Optional<String> command(JsonNode root, JsonNode payload) {
        return firstText(root, "cmd", "command")
            .or(() -> firstText(payload, "cmd", "command"))
            .or(() -> firstText(root.path("arguments"), "cmd", "command", "shell_command"))
            .or(() -> firstText(payload.path("arguments"), "cmd", "command", "shell_command"))
            .or(() -> firstText(payload.path("input"), "cmd", "command", "shell_command"));
    }

    private String role(JsonNode root, JsonNode payload) {
        return firstText(root, "role")
            .or(() -> firstText(payload, "role"))
            .or(() -> firstText(root.path("message"), "role"))
            .or(() -> firstText(root.path("item"), "role"))
            .map(value -> value.toLowerCase(Locale.ROOT))
            .orElse("unknown");
    }

    private String toolName(JsonNode root, JsonNode payload) {
        return firstText(root, "tool_name", "toolName", "name")
            .or(() -> firstText(payload, "tool_name", "toolName", "name"))
            .or(() -> firstText(root.path("tool_call"), "name", "tool_name"))
            .or(() -> firstText(payload.path("tool_call"), "name", "tool_name"))
            .orElse("");
    }

    private Optional<Long> eventTimeMs(JsonNode root, JsonNode payload) {
        for (JsonNode node : List.of(root, payload)) {
            Optional<String> text = firstText(node, "timestamp", "time", "event_time", "created_at");
            if (text.isPresent()) {
                try {
                    return Optional.of(Instant.parse(text.get()).toEpochMilli());
                } catch (Exception ignored) {
                    try {
                        return Optional.of(Long.parseLong(text.get()));
                    } catch (Exception ignoredAgain) {
                        // Continue with numeric fields below.
                    }
                }
            }
            for (String field : List.of("timestamp_ms", "created_at_ms", "time_ms")) {
                JsonNode value = node.path(field);
                if (value.isNumber()) {
                    return Optional.of(value.asLong());
                }
            }
        }
        return Optional.empty();
    }

    private Optional<String> firstText(JsonNode node, String... names) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return Optional.empty();
        }
        for (String name : names) {
            JsonNode value = node.path(name);
            if (value.isTextual() && !value.asText().isBlank()) {
                return Optional.of(value.asText());
            }
            if (value.isNumber()) {
                return Optional.of(value.asText());
            }
        }
        return Optional.empty();
    }

    private List<String> keywords(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return List.of();
        }
        Set<String> terms = new LinkedHashSet<>();
        for (String token : prompt.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (token.length() >= 3 && !List.of("the", "and", "for", "with", "from", "this", "that", "into").contains(token)) {
                terms.add(token);
            }
        }
        return List.copyOf(terms);
    }

    private List<FileInteraction> toList(Map<String, MutableInteraction> values) {
        return values.values().stream()
            .map(value -> new FileInteraction(value.path, value.action, value.count, value.firstSeenAt, value.lastSeenAt, null))
            .toList();
    }

    private String normalizePath(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.replace('\\', '/').trim();
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        return normalized;
    }

    private boolean ignoredPath(String path) {
        return path.startsWith(".git/") || path.startsWith("node_modules/") || path.startsWith("target/") || path.startsWith("build/");
    }

    private boolean isFailure(JsonNode root, JsonNode payload) {
        String status = firstText(root, "status").or(() -> firstText(payload, "status")).orElse("").toLowerCase(Locale.ROOT);
        String type = firstText(root, "type", "event_type").orElse("").toLowerCase(Locale.ROOT);
        return status.contains("fail") || status.contains("error") || type.contains("fail") || type.contains("error");
    }

    private String commandPreview(String value) {
        String normalized = value.replaceAll("\\s+", " ").trim()
            .replaceAll("(?i)(password|token|secret|api[_-]?key)=\\S+", "$1=<redacted>");
        return normalized.length() <= MAX_COMMAND_LENGTH ? normalized : normalized.substring(0, MAX_COMMAND_LENGTH);
    }

    private SessionContextExtraction empty() {
        return new SessionContextExtraction("", List.of(), List.of(), List.of(), List.of(), List.of(), null, "unknown");
    }

    private static class MutableInteraction {
        private final String path;
        private final FileInteractionAction action;
        private int count;
        private long firstSeenAt;
        private long lastSeenAt;

        private MutableInteraction(String path, FileInteractionAction action, int count, long firstSeenAt, long lastSeenAt) {
            this.path = path;
            this.action = action;
            this.count = count;
            this.firstSeenAt = firstSeenAt;
            this.lastSeenAt = lastSeenAt;
        }
    }

    private record ActionTarget(FileInteractionAction action, Map<String, MutableInteraction> map) {}
}
