package com.taskflow.workflow_service.executor;

import com.taskflow.workflow_service.model.TaskDefinition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ShellTaskExecutor implements TaskExecutor {

    @Override
    public boolean supports(String type) {
        return "shell".equalsIgnoreCase(type);
    }

    @Override
    public TaskResult execute(TaskContext context, TaskDefinition definition) {
        String command = definition.getCommand();
        int timeoutSeconds = definition.getTimeoutSeconds() != null ? definition.getTimeoutSeconds() : 300;

        log.info("Executing shell task '{}' for job {}: {}", context.getTaskId(), context.getJobId(), command);

        try {
            // Create process builder for shell command
            ProcessBuilder processBuilder = new ProcessBuilder();

            // Determine shell based on OS
            if (System.getProperty("os.name").toLowerCase().contains("windows")) {
                processBuilder.command("cmd.exe", "/c", command);
            } else {
                processBuilder.command("bash", "-c", command);
            }

            // Redirect error stream to output stream
            processBuilder.redirectErrorStream(true);

            // Start process
            Process process = processBuilder.start();

            // Wait for process to complete with timeout
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);

            if (!finished) {
                // Timeout occurred
                process.destroyForcibly();
                log.error("Task '{}' timed out after {} seconds", context.getTaskId(), timeoutSeconds);
                return TaskResult.failed("Task timed out after " + timeoutSeconds + " seconds");
            }

            // Get exit code
            int exitCode = process.exitValue();

            // Read output
            String output = readOutput(process);

            log.info("Task '{}' completed with exit code {}", context.getTaskId(), exitCode);

            if (exitCode == 0) {
                return TaskResult.success(output);
            } else {
                return TaskResult.failed(exitCode, output);
            }

        } catch (IOException e) {
            log.error("IOException while executing task '{}': {}", context.getTaskId(), e.getMessage());
            return TaskResult.failed("IO Error: " + e.getMessage());
        } catch (InterruptedException e) {
            log.error("Task '{}' was interrupted", context.getTaskId());
            Thread.currentThread().interrupt();
            return TaskResult.failed("Task was interrupted: " + e.getMessage());
        }
    }

    private String readOutput(Process process) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }
}
