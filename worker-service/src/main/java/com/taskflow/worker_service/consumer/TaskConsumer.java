package com.taskflow.worker_service.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.worker_service.event.TaskCompletedEvent;
import com.taskflow.worker_service.event.TaskDispatchEvent;
import com.taskflow.worker_service.executor.ShellTaskExecutor;
import com.taskflow.worker_service.executor.SqlTaskExecutor;
import com.taskflow.worker_service.executor.TaskResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
public class TaskConsumer {

    private final ShellTaskExecutor shellTaskExecutor;
    private final SqlTaskExecutor sqlTaskExecutor;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public TaskConsumer(
            ShellTaskExecutor shellTaskExecutor,
            SqlTaskExecutor sqlTaskExecutor,
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper) {
        this.shellTaskExecutor = shellTaskExecutor;
        this.sqlTaskExecutor = sqlTaskExecutor;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${taskflow.kafka.topic.task-dispatch}",
            groupId = "${spring.kafka.consumer.group-id}",
            concurrency = "3"
    )
    public void handleTask(String message) {
        try {
            TaskDispatchEvent event = objectMapper.readValue(message, TaskDispatchEvent.class);

            log.info("Received task: {} (type: {})", event.getTaskId(), event.getTaskType());

            TaskResult result;
            String taskType = event.getTaskType().toLowerCase();  // FIXED: Changed from getType()

            // Execute based on task type
            switch (taskType) {
                case "shell":
                    String command = (String) event.getDefinition().get("command");
                    result = shellTaskExecutor.execute(command, event.getDefinition());
                    break;

                case "sql":
                    String query = (String) event.getDefinition().get("query");
                    result = sqlTaskExecutor.execute(query, event.getDefinition());
                    break;

                default:
                    log.error("Unsupported task type: {}", event.getTaskType());
                    result = TaskResult.builder()
                            .success(false)
                            .exitCode(1)
                            .errorMessage("Unsupported task type: " + event.getTaskType())
                            .durationMs(0L)
                            .build();
            }

            // Publish completion event
            publishCompletionEvent(event, result);

        } catch (Exception e) {
            log.error("Error processing task: {}", e.getMessage(), e);
        }
    }

    private void publishCompletionEvent(TaskDispatchEvent dispatchEvent, TaskResult result) {
        try {
            TaskCompletedEvent completedEvent = TaskCompletedEvent.builder()
                    .taskId(dispatchEvent.getTaskId())
                    .jobId(dispatchEvent.getJobId())
                    // REMOVED: .workflowId() - this field doesn't exist
                    .status(result.isSuccess() ? "SUCCESS" : "FAILED")
                    .exitCode(result.getExitCode())
                    .output(result.getOutput())
                    .errorMessage(result.getErrorMessage())
                    .completedAt(LocalDateTime.now())
                    .build();

            String eventJson = objectMapper.writeValueAsString(completedEvent);
            kafkaTemplate.send("taskflow.task.completed", eventJson);

            log.info("Published completion event for task: {} (status: {})",
                    dispatchEvent.getTaskId(), completedEvent.getStatus());

        } catch (Exception e) {
            log.error("Failed to publish completion event: {}", e.getMessage(), e);
        }
    }

}
