package com.taskflow.worker_service.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.worker_service.event.TaskCompletedEvent;
import com.taskflow.worker_service.event.TaskDispatchEvent;
import com.taskflow.worker_service.executor.ShellTaskExecutor;
import com.taskflow.worker_service.executor.TaskResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskConsumer {

    private final ShellTaskExecutor shellTaskExecutor;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${taskflow.kafka.topic.task-completed}")
    private String taskCompletedTopic;

    @KafkaListener(
            topics = "${taskflow.kafka.topic.task-dispatch}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consumeTask(String message) {
        try {
            // Manually deserialize JSON string to TaskDispatchEvent
            TaskDispatchEvent event = objectMapper.readValue(message, TaskDispatchEvent.class);

            log.info("Received task: {} ({}), jobId: {}",
                    event.getTaskName(), event.getTaskId(), event.getJobId());

            // Execute task based on type
            TaskResult result;

            if ("shell".equals(event.getTaskType())) {
                String command = (String) event.getDefinition().get("command");
                result = shellTaskExecutor.execute(command, event.getDefinition());
            } else {
                log.error("Unsupported task type: {}", event.getTaskType());
                result = TaskResult.builder()
                        .success(false)
                        .exitCode(-1)
                        .errorMessage("Unsupported task type: " + event.getTaskType())
                        .durationMs(0L)
                        .build();
            }

            // Send completion event
            TaskCompletedEvent completedEvent = TaskCompletedEvent.builder()
                    .taskId(event.getTaskId())
                    .jobId(event.getJobId())
                    .status(result.isSuccess() ? "SUCCESS" : "FAILED")
                    .exitCode(result.getExitCode())
                    .output(result.getOutput())
                    .errorMessage(result.getErrorMessage())
                    .durationMs(result.getDurationMs())
                    .completedAt(LocalDateTime.now())
                    .build();

            // Serialize completion event to JSON string
            String completedJson = objectMapper.writeValueAsString(completedEvent);
            kafkaTemplate.send(taskCompletedTopic, event.getTaskId().toString(), completedJson);

            log.info("Task {} completed with status: {}, duration: {}ms",
                    event.getTaskId(), completedEvent.getStatus(), result.getDurationMs());

        } catch (Exception e) {
            log.error("Error processing task: {}", e.getMessage(), e);
        }
    }
}
