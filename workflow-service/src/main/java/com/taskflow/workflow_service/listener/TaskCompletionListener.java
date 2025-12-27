package com.taskflow.workflow_service.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.workflow_service.entity.Job;
import com.taskflow.workflow_service.entity.JobStatus;
import com.taskflow.workflow_service.entity.TaskExecution;
import com.taskflow.workflow_service.entity.TaskStatus;
import com.taskflow.workflow_service.entity.Workflow;
import com.taskflow.workflow_service.event.TaskCompletedEvent;
import com.taskflow.workflow_service.model.TaskDefinition;
import com.taskflow.workflow_service.model.WorkflowDefinition;
import com.taskflow.workflow_service.repository.JobRepository;
import com.taskflow.workflow_service.repository.TaskExecutionRepository;
import com.taskflow.workflow_service.service.TaskDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskCompletionListener {

    private final TaskExecutionRepository taskExecutionRepository;
    private final JobRepository jobRepository;
    private final ObjectMapper objectMapper;
    private final TaskDispatcher taskDispatcher;

    @KafkaListener(
            topics = "${taskflow.kafka.topic.task-completed}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void handleTaskCompletion(String message) {
        try {
            TaskCompletedEvent event = objectMapper.readValue(message, TaskCompletedEvent.class);
            final UUID taskId = event.getTaskId();

            log.info("Received task completion event for task: {}, status: {}", taskId, event.getStatus());

            // Find task
            TaskExecution task = taskExecutionRepository.findById(taskId)
                    .orElseThrow(() -> new RuntimeException("Task not found: " + taskId));

            // Update task status
            task.setStatus(TaskStatus.valueOf(event.getStatus()));
            task.setExitCode(event.getExitCode());
            task.setOutput(event.getOutput());
            task.setErrorMessage(event.getErrorMessage());
            task.setCompletedAt(event.getCompletedAt());
            taskExecutionRepository.save(task);

            log.info("Updated task {} with status: {}", taskId, event.getStatus());

            // NEW: If task succeeded, dispatch dependent tasks
            if (TaskStatus.SUCCESS.equals(task.getStatus())) {
                dispatchDependentTasks(task);
            }

            // Check if job is complete
            checkJobCompletion(task.getJob().getId());

        } catch (Exception e) {
            log.error("Failed to process task completion event: {}", e.getMessage(), e);
        }
    }

    // NEW: Dispatch tasks that depend on the completed task
    private void dispatchDependentTasks(TaskExecution completedTask) {
        Job job = completedTask.getJob();
        Workflow workflow = job.getWorkflow();
        String completedTaskId = completedTask.getTaskId();

        log.info("Checking for tasks dependent on: {}", completedTaskId);

        // Parse workflow definition
        WorkflowDefinition definition = parseDefinition(workflow.getDefinition());

        // Find all PENDING tasks for this job
        List<TaskExecution> pendingTasks = taskExecutionRepository
                .findByJobIdAndStatus(job.getId(), TaskStatus.PENDING);

        for (TaskExecution pendingTask : pendingTasks) {
            TaskDefinition taskDef = definition.getTasks().get(pendingTask.getTaskId());

            if (taskDef == null) {
                log.warn("Task definition not found for: {}", pendingTask.getTaskId());
                continue;
            }

            // Check if all dependencies are complete
            if (allDependenciesComplete(pendingTask, taskDef, job.getId())) {
                log.info("All dependencies complete for task: {}. Dispatching to Kafka.",
                        pendingTask.getTaskId());

                // Dispatch to Kafka
                taskDispatcher.dispatchTask(pendingTask, taskDef);

                // Update status to RUNNING
                pendingTask.setStatus(TaskStatus.RUNNING);
                pendingTask.setStartedAt(LocalDateTime.now());
                taskExecutionRepository.save(pendingTask);
            } else {
                log.debug("Task {} still waiting for dependencies", pendingTask.getTaskId());
            }
        }
    }

    private boolean allDependenciesComplete(TaskExecution task, TaskDefinition taskDef, UUID jobId) {
        List<String> dependencies = taskDef.getDependsOn();

        if (dependencies == null || dependencies.isEmpty()) {
            return true; // No dependencies
        }

        for (String depTaskId : dependencies) {
            TaskExecution depTask = taskExecutionRepository
                    .findByJobIdAndTaskId(jobId, depTaskId)
                    .orElse(null);

            if (depTask == null) {
                log.warn("Dependency task not found: {}", depTaskId);
                return false;
            }

            if (!TaskStatus.SUCCESS.equals(depTask.getStatus())) {
                log.debug("Dependency {} not yet complete (status: {})", depTaskId, depTask.getStatus());
                return false;
            }
        }

        return true; // All dependencies are SUCCESS
    }

    private void checkJobCompletion(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found: " + jobId));

        log.info("Checking job completion for job: {}", job.getId());

        List<TaskExecution> tasks = taskExecutionRepository.findByJobIdOrderByCreatedAt(jobId);

        if (tasks.isEmpty()) {
            log.warn("Job {} has no tasks", jobId);
            return;
        }

        long totalTasks = tasks.size();
        long completedTasks = tasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.SUCCESS || t.getStatus() == TaskStatus.FAILED)
                .count();
        long successfulTasks = tasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.SUCCESS)
                .count();
        long failedTasks = tasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.FAILED)
                .count();

        log.info("Job {} status: total={}, completed={}, success={}, failed={}",
                jobId, totalTasks, completedTasks, successfulTasks, failedTasks);

        if (completedTasks < totalTasks) {
            log.info("Job {} is still running. {}/{} tasks completed",
                    jobId, completedTasks, totalTasks);
            return;
        }

        // All tasks complete
        if (failedTasks > 0) {
            job.setStatus(JobStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
            log.info("Job {} marked as FAILED ({} tasks failed)", jobId, failedTasks);
        } else {
            job.setStatus(JobStatus.SUCCESS);
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
            log.info("Job {} marked as SUCCESS (all {} tasks completed)", jobId, totalTasks);
        }
    }

    private WorkflowDefinition parseDefinition(String json) {
        try {
            return objectMapper.readValue(json, WorkflowDefinition.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse workflow definition", e);
        }
    }
}
