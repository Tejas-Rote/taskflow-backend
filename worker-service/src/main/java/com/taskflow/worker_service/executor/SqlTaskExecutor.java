package com.taskflow.worker_service.executor;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class SqlTaskExecutor {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public SqlTaskExecutor(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public TaskResult execute(String query, Map<String, Object> definition) {
        long startTime = System.currentTimeMillis();

        if (query == null || query.trim().isEmpty()) {
            return TaskResult.builder()
                    .success(false)
                    .exitCode(1)
                    .errorMessage("SQL query is required")
                    .durationMs(0L)
                    .build();
        }

        try {
            log.info("Executing SQL query: {}", query);

            // Get timeout (default 300 seconds)
            Integer timeoutSeconds = (Integer) definition.getOrDefault("timeoutSeconds", 300);

            // Set query timeout on JdbcTemplate
            jdbcTemplate.setQueryTimeout(timeoutSeconds);

            String trimmedQuery = query.trim().toUpperCase();
            String output;
            int rowsAffected = 0;

            // Execute query based on type
            if (trimmedQuery.startsWith("SELECT")) {
                // SELECT query - return results as JSON
                List<Map<String, Object>> results = jdbcTemplate.queryForList(query);
                rowsAffected = results.size();
                output = objectMapper.writeValueAsString(Map.of(
                        "rows", results,
                        "count", rowsAffected
                ));
                log.info("SELECT query returned {} rows", rowsAffected);
            } else {
                // INSERT, UPDATE, DELETE, etc.
                rowsAffected = jdbcTemplate.update(query);
                output = String.format("Query executed successfully. Rows affected: %d", rowsAffected);
                log.info("Query affected {} rows", rowsAffected);
            }

            long duration = System.currentTimeMillis() - startTime;

            return TaskResult.builder()
                    .success(true)
                    .exitCode(0)
                    .output(output)
                    .durationMs(duration)
                    .build();

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("SQL execution failed: {}", e.getMessage(), e);

            return TaskResult.builder()
                    .success(false)
                    .exitCode(1)
                    .errorMessage("SQL execution failed: " + e.getMessage())
                    .durationMs(duration)
                    .build();
        }
    }
}
