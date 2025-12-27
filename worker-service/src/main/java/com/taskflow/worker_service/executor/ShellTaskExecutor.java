package com.taskflow.worker_service.executor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class ShellTaskExecutor {

    public TaskResult execute(String command, Map<String, Object> definition) {
        long startTime = System.currentTimeMillis();

        try {
            log.info("Executing shell command: {}", command);

            // Get timeout (default 300 seconds)
            Integer timeoutSeconds = (Integer) definition.getOrDefault("timeoutSeconds", 300);

            // Execute command
            ProcessBuilder processBuilder = new ProcessBuilder();

            // Use appropriate shell based on OS
            if (System.getProperty("os.name").toLowerCase().contains("windows")) {
                processBuilder.command("cmd.exe", "/c", command);
            } else {
                processBuilder.command("sh", "-c", command);
            }

            // Set environment variables if provided
            if (definition.containsKey("env")) {
                @SuppressWarnings("unchecked")
                Map<String, String> env = (Map<String, String>) definition.get("env");
                processBuilder.environment().putAll(env);
            }

            Process process = processBuilder.start();

            // Wait for process to complete with timeout
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);

            if (!finished) {
                process.destroyForcibly();
                long duration = System.currentTimeMillis() - startTime;
                return TaskResult.builder()
                        .success(false)
                        .exitCode(-1)
                        .errorMessage("Task timed out after " + timeoutSeconds + " seconds")
                        .durationMs(duration)
                        .build();
            }

            // Read output
            StringBuilder output = new StringBuilder();
            StringBuilder errorOutput = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }

            try (BufferedReader errorReader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = errorReader.readLine()) != null) {
                    errorOutput.append(line).append("\n");
                }
            }

            int exitCode = process.exitValue();
            long duration = System.currentTimeMillis() - startTime;

            boolean success = exitCode == 0;

            log.info("Command completed with exit code: {}, duration: {}ms", exitCode, duration);

            return TaskResult.builder()
                    .success(success)
                    .exitCode(exitCode)
                    .output(output.toString().trim())
                    .errorMessage(success ? null : errorOutput.toString().trim())
                    .durationMs(duration)
                    .build();

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Error executing command: {}", command, e);

            return TaskResult.builder()
                    .success(false)
                    .exitCode(-1)
                    .errorMessage("Execution error: " + e.getMessage())
                    .durationMs(duration)
                    .build();
        }
    }
}
