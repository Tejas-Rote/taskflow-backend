package com.taskflow.workflow_service.executor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.workflow_service.model.TaskDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class SqlTaskExecutor implements TaskExecutor {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(String type) {
        return "sql".equalsIgnoreCase(type);
    }

    @Override
    @Transactional
    public TaskResult execute(TaskContext context, TaskDefinition definition) {
        String query = definition.getCommand(); // Using 'command' field for SQL query

        if (query == null || query.trim().isEmpty()) {
            return TaskResult.failed("SQL query is empty");
        }

        log.info("Executing SQL task for job: {}, task: {}", context.getJobId(), context.getTaskId());
        log.debug("SQL Query: {}", query);

        try {
            // Set query timeout (default 5 minutes if not specified)
            int timeoutSeconds = definition.getTimeoutSeconds() != null
                    ? definition.getTimeoutSeconds()
                    : 300;

            jdbcTemplate.setQueryTimeout(timeoutSeconds);

            // Determine query type and execute
            if (isSelectQuery(query)) {
                return executeSelectQuery(query);
            } else {
                return executeUpdateQuery(query);
            }

        } catch (Exception e) {
            log.error("SQL execution failed for task: {}", context.getTaskId(), e);
            return TaskResult.failed("SQL Error: " + e.getMessage());
        }
    }

    private boolean isSelectQuery(String query) {
        String trimmed = query.trim().toUpperCase();
        return trimmed.startsWith("SELECT") || trimmed.startsWith("WITH");
    }

    private TaskResult executeSelectQuery(String query) {
        try {
            List<Map<String, Object>> results = jdbcTemplate.queryForList(query);

            String output = String.format("Query returned %d row(s)", results.size());

            // Include sample data if result set is small
            if (results.size() <= 10 && !results.isEmpty()) {
                try {
                    String jsonResults = objectMapper.writeValueAsString(results);
                    output += "\nResults: " + jsonResults;
                } catch (JsonProcessingException e) {
                    log.warn("Failed to serialize results to JSON", e);
                }
            }

            log.info("SELECT query returned {} rows", results.size());
            return TaskResult.success(output);

        } catch (Exception e) {
            log.error("SELECT query failed", e);
            return TaskResult.failed("Query failed: " + e.getMessage());
        }
    }

    private TaskResult executeUpdateQuery(String query) {
        try {
            int rowsAffected = jdbcTemplate.update(query);

            String output = String.format("Query affected %d row(s)", rowsAffected);
            log.info("UPDATE/DELETE/INSERT query affected {} rows", rowsAffected);

            return TaskResult.success(output);

        } catch (Exception e) {
            log.error("UPDATE/DELETE/INSERT query failed", e);
            return TaskResult.failed("Query failed: " + e.getMessage());
        }
    }
}
