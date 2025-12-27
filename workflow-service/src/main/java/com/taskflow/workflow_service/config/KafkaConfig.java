package com.taskflow.workflow_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Value("${taskflow.kafka.topic.task-dispatch}")
    private String taskDispatchTopic;

    @Value("${taskflow.kafka.topic.task-completed}")
    private String taskCompletedTopic;

    @Value("${taskflow.kafka.topic.job-events}")
    private String jobEventsTopic;

    @Value("${taskflow.kafka.topic.dlq}")
    private String dlqTopic;

    // Removed RecordMessageConverter - using String serialization

    @Bean
    public NewTopic taskDispatchTopic() {
        return TopicBuilder.name(taskDispatchTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic taskCompletedTopic() {
        return TopicBuilder.name(taskCompletedTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic jobEventsTopic() {
        return TopicBuilder.name(jobEventsTopic)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic dlqTopic() {
        return TopicBuilder.name(dlqTopic)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
