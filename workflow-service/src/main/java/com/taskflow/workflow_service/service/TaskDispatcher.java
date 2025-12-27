package com.taskflow.workflow_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.workflow_service.entity.TaskExecution;
import com.taskflow.workflow_service.event.TaskDispatchEvent;
import com.taskflow.workflow_service.model.TaskDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskDispatcher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${taskflow.kafka.topic.task-dispatch}")
    private String taskDispatchTopic;

    public void dispatchTask(TaskExecution taskExecution, TaskDefinition taskDefinition) {
        try {
            // Build event
            TaskDispatchEvent event = TaskDispatchEvent.builder()
                    .taskId(taskExecution.getId())
                    .jobId(taskExecution.getJob().getId())
                    .workflowId(taskExecution.getJob().getWorkflow().getId())
                    .taskName(taskExecution.getTaskId())
                    .taskType(taskDefinition.getType())
                    .definition(convertTaskDefinitionToMap(taskDefinition))
                    .attempt(taskExecution.getAttempt())
                    .maxRetries(taskExecution.getJob().getMaxRetries())
                    .timestamp(LocalDateTime.now())
                    .build();

            // Serialize to JSON string
            String message = objectMapper.writeValueAsString(event);

            // Use workflowId as partition key
            String partitionKey = taskExecution.getJob().getWorkflow().getId().toString();

            // Send to Kafka
            kafkaTemplate.send(taskDispatchTopic, partitionKey, message);

            log.info("Dispatched task {} to Kafka topic: {}", taskExecution.getId(), taskDispatchTopic);

        } catch (Exception e) {
            log.error("Failed to dispatch task {} to Kafka", taskExecution.getId(), e);
            throw new RuntimeException("Failed to dispatch task to Kafka", e);
        }
    }

    private Map<String, Object> convertTaskDefinitionToMap(TaskDefinition taskDefinition) {
        Map<String, Object> map = new HashMap<>();
        map.put("type", taskDefinition.getType());
        map.put("command", taskDefinition.getCommand());
        map.put("timeoutSeconds", taskDefinition.getTimeoutSeconds());

        if (taskDefinition.getEnv() != null && !taskDefinition.getEnv().isEmpty()) {
            map.put("env", taskDefinition.getEnv());
        }

        if (taskDefinition.getDependsOn() != null && !taskDefinition.getDependsOn().isEmpty()) {
            map.put("dependsOn", taskDefinition.getDependsOn());
        }

        return map;
    }
}
