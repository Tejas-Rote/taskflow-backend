package com.taskflow.workflow_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.workflow_service.entity.TaskExecution;
import com.taskflow.workflow_service.event.TaskDispatchEvent;
import com.taskflow.workflow_service.model.TaskDefinition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class TaskDispatcher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${taskflow.kafka.topic.task-dispatch}")
    private String taskDispatchTopic;

    public TaskDispatcher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void dispatchTask(TaskExecution taskExecution, TaskDefinition taskDef) {
        try {
            // Build definition map with ALL fields
            Map<String, Object> definition = new HashMap<>();

            // Add command (for shell tasks)
            if (taskDef.getCommand() != null) {
                definition.put("command", taskDef.getCommand());
            }

            // Add query (for SQL tasks)
            if (taskDef.getQuery() != null) {
                definition.put("query", taskDef.getQuery());
            }

            // Add timeout
            definition.put("timeoutSeconds", taskDef.getTimeoutSeconds());

            // Add environment variables
            if (taskDef.getEnv() != null && !taskDef.getEnv().isEmpty()) {
                definition.put("env", taskDef.getEnv());
            }

            // Build dispatch event
            TaskDispatchEvent event = TaskDispatchEvent.builder()
                    .taskId(taskExecution.getId())
                    .jobId(taskExecution.getJob().getId())
                    .workflowId(taskExecution.getJob().getWorkflow().getId())
                    .taskName(taskExecution.getTaskId())
                    .taskType(taskDef.getType())
                    .definition(definition)
                    .attempt(taskExecution.getAttempt())
                    .maxRetries(taskExecution.getJob().getMaxRetries())
                    .timestamp(LocalDateTime.now())
                    .build();

            // Serialize to JSON
            String eventJson = objectMapper.writeValueAsString(event);

            // Send to Kafka
            kafkaTemplate.send(taskDispatchTopic, taskExecution.getId().toString(), eventJson);

            log.info("Dispatched task {} (type: {}) to Kafka topic: {}",
                    taskExecution.getTaskId(), taskDef.getType(), taskDispatchTopic);

        } catch (Exception e) {
            log.error("Failed to dispatch task {} to Kafka", taskExecution.getTaskId(), e);
            throw new RuntimeException("Failed to dispatch task", e);
        }
    }
}
