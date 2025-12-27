package com.taskflow.workflow_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.workflow_service.dto.JobResponse;
import com.taskflow.workflow_service.dto.TaskExecutionResponse;
import com.taskflow.workflow_service.entity.*;
import com.taskflow.workflow_service.executor.TaskContext;
import com.taskflow.workflow_service.executor.TaskExecutor;
import com.taskflow.workflow_service.executor.TaskResult;
import com.taskflow.workflow_service.model.TaskDefinition;
import com.taskflow.workflow_service.model.WorkflowDefinition;
import com.taskflow.workflow_service.repository.JobRepository;
import com.taskflow.workflow_service.repository.TaskExecutionRepository;
import com.taskflow.workflow_service.repository.WorkflowRepository;
import com.taskflow.workflow_service.validator.DAGValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class JobExecutionService {

    private final WorkflowRepository workflowRepository;
    private final JobRepository jobRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final DAGValidator dagValidator;
    private final List<TaskExecutor> taskExecutors;
    private final ObjectMapper objectMapper;
    private final RetryService retryService;
    private final TaskDispatcher taskDispatcher;

    @Value("${taskflow.execution.mode:kafka}")
    private String executionMode;

    // Constructor with @Lazy to break circular dependency
    public JobExecutionService(
            WorkflowRepository workflowRepository,
            JobRepository jobRepository,
            TaskExecutionRepository taskExecutionRepository,
            DAGValidator dagValidator,
            List<TaskExecutor> taskExecutors,
            ObjectMapper objectMapper,
            @Lazy RetryService retryService,
            TaskDispatcher taskDispatcher) {
        this.workflowRepository = workflowRepository;
        this.jobRepository = jobRepository;
        this.taskExecutionRepository = taskExecutionRepository;
        this.dagValidator = dagValidator;
        this.taskExecutors = taskExecutors;
        this.objectMapper = objectMapper;
        this.retryService = retryService;
        this.taskDispatcher = taskDispatcher;
    }

    @Transactional
    public JobResponse triggerJob(UUID workflowId) {
        log.info("Triggering job in {} mode", executionMode);

        if ("direct".equalsIgnoreCase(executionMode)) {
            return triggerJobDirect(workflowId);
        } else {
            return triggerJobKafka(workflowId);
        }
    }

    @Transactional
    public void executeJob(UUID jobId) {
        log.info("Executing job {} in {} mode", jobId, executionMode);

        if ("direct".equalsIgnoreCase(executionMode)) {
            executeJobDirect(jobId);
        } else {
            executeJobKafka(jobId);
        }
    }

    // ========== KAFKA MODE (Phase 3) ==========

//    @Transactional
//    public JobResponse triggerJobKafka(UUID workflowId) {
//        Workflow workflow = workflowRepository.findById(workflowId)
//                .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + workflowId));
//
//        if (!workflow.getEnabled()) {
//            throw new IllegalArgumentException("Workflow is disabled: " + workflow.getName());
//        }
//
//        log.info("Triggering job for workflow: {} (Kafka mode)", workflow.getName());
//
//        // Create job
//        Job job = new Job();
//        job.setWorkflow(workflow);
//        job.setStatus(JobStatus.PENDING);
//        job.setScheduledAt(LocalDateTime.now());
//        job.setRetryCount(0);
//        job = jobRepository.save(job);
//
//        // Parse workflow definition
//        WorkflowDefinition definition = parseDefinition(workflow.getDefinition());
//
//        // Compute execution order
//        List<String> executionOrder = dagValidator.topologicalSort(definition);
//        log.info("Execution order for job {}: {}", job.getId(), executionOrder);
//
//        // Update job to RUNNING
//        job.setStatus(JobStatus.RUNNING);
//        job.setStartedAt(LocalDateTime.now());
//        job = jobRepository.save(job);
//
//        List<TaskExecution> taskExecutions = new ArrayList<>();
//
//        // Create task executions and dispatch to Kafka
//        for (String taskId : executionOrder) {
//            TaskDefinition taskDef = definition.getTasks().get(taskId);
//
//            // Create task execution record
//            TaskExecution taskExecution = new TaskExecution();
//            taskExecution.setJob(job);
//            taskExecution.setTaskId(taskId);
//            taskExecution.setStatus(TaskStatus.PENDING);
//            taskExecution.setAttempt(1);
//            taskExecution.setCreatedAt(LocalDateTime.now());
//            taskExecution = taskExecutionRepository.save(taskExecution);
//
//            log.info("Created task execution: {} for task: {}", taskExecution.getId(), taskId);
//
//            // Dispatch to Kafka
//            taskDispatcher.dispatchTask(taskExecution, taskDef);
//
//            // Update status to RUNNING (dispatched)
//            taskExecution.setStatus(TaskStatus.RUNNING);
//            taskExecution.setStartedAt(LocalDateTime.now());
//            taskExecution = taskExecutionRepository.save(taskExecution);
//
//            taskExecutions.add(taskExecution);
//        }
//
//        log.info("Job {} dispatched all tasks to Kafka", job.getId());
//
//        // Return response immediately (non-blocking)
//        return buildJobResponse(job, taskExecutions, workflow.getName());
//    }

    @Transactional
    public JobResponse triggerJobKafka(UUID workflowId) {
        Workflow workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + workflowId));

        if (!workflow.getEnabled()) {
            throw new IllegalArgumentException("Workflow is disabled: " + workflow.getName());
        }

        log.info("Triggering job for workflow: {} (Kafka mode with dependencies)", workflow.getName());

        // Create job
        Job job = new Job();
        job.setWorkflow(workflow);
        job.setStatus(JobStatus.PENDING);
        job.setScheduledAt(LocalDateTime.now());
        job.setRetryCount(0);
        job = jobRepository.save(job);

        // Parse workflow definition
        WorkflowDefinition definition = parseDefinition(workflow.getDefinition());

        // Compute execution order
        List<String> executionOrder = dagValidator.topologicalSort(definition);
        log.info("Execution order for job {}: {}", job.getId(), executionOrder);

        // Update job to RUNNING
        job.setStatus(JobStatus.RUNNING);
        job.setStartedAt(LocalDateTime.now());
        job = jobRepository.save(job);

        List<TaskExecution> taskExecutions = new ArrayList<>();

        // Create ALL task execution records first (but don't dispatch yet)
        for (String taskId : executionOrder) {
            TaskExecution taskExecution = new TaskExecution();
            taskExecution.setJob(job);
            taskExecution.setTaskId(taskId);
            taskExecution.setStatus(TaskStatus.PENDING);
            taskExecution.setAttempt(1);
            taskExecution.setCreatedAt(LocalDateTime.now());
            taskExecution = taskExecutionRepository.save(taskExecution);
            taskExecutions.add(taskExecution);
            log.info("Created task execution: {} for task: {}", taskExecution.getId(), taskId);
        }

        // NOW: Dispatch ONLY root tasks (tasks with no dependencies)
        for (TaskExecution taskExecution : taskExecutions) {
            String taskId = taskExecution.getTaskId();
            TaskDefinition taskDef = definition.getTasks().get(taskId);

            if (hasNoDependencies(taskDef)) {
                log.info("Dispatching ROOT task (no dependencies): {}", taskId);
                taskDispatcher.dispatchTask(taskExecution, taskDef);

                // Update status to RUNNING
                taskExecution.setStatus(TaskStatus.RUNNING);
                taskExecution.setStartedAt(LocalDateTime.now());
                taskExecutionRepository.save(taskExecution);
            } else {
                log.info("Task {} has dependencies: {}. Keeping PENDING.",
                        taskId, taskDef.getDependsOn());
            }
        }

        log.info("Job {} dispatched root tasks to Kafka", job.getId());

        return buildJobResponse(job, taskExecutions, workflow.getName());
    }

    private boolean hasNoDependencies(TaskDefinition taskDef) {
        return taskDef.getDependsOn() == null || taskDef.getDependsOn().isEmpty();
    }

    @Transactional
    public void executeJobKafka(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        Workflow workflow = job.getWorkflow();

        if (!workflow.getEnabled()) {
            throw new IllegalArgumentException("Cannot execute job for disabled workflow: " + workflow.getName());
        }

        log.info("Executing job: {} for workflow: {} (Kafka mode)", jobId, workflow.getName());

        // Parse workflow definition
        WorkflowDefinition definition = parseDefinition(workflow.getDefinition());

        // Compute execution order
        List<String> executionOrder = dagValidator.topologicalSort(definition);
        log.info("Execution order for job {}: {}", jobId, executionOrder);

        // Start job execution
        job.setStatus(JobStatus.RUNNING);
        job.setStartedAt(LocalDateTime.now());
        job = jobRepository.save(job);

        // Create and dispatch all tasks
        for (String taskId : executionOrder) {
            TaskDefinition taskDef = definition.getTasks().get(taskId);

            // Create task execution record
            TaskExecution taskExecution = new TaskExecution();
            taskExecution.setJob(job);
            taskExecution.setTaskId(taskId);
            taskExecution.setStatus(TaskStatus.PENDING);
            taskExecution.setAttempt(job.getRetryCount() + 1);
            taskExecution.setCreatedAt(LocalDateTime.now());
            taskExecution = taskExecutionRepository.save(taskExecution);

            log.info("Created task execution: {} for task: {}", taskExecution.getId(), taskId);

            // Dispatch to Kafka
            taskDispatcher.dispatchTask(taskExecution, taskDef);

            // Update status to RUNNING
            taskExecution.setStatus(TaskStatus.RUNNING);
            taskExecution.setStartedAt(LocalDateTime.now());
            taskExecutionRepository.save(taskExecution);
        }

        log.info("Job {} dispatched all tasks to Kafka", jobId);
    }

    // ========== DIRECT MODE (Phase 2) ==========

    @Transactional
    public JobResponse triggerJobDirect(UUID workflowId) {
        Workflow workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + workflowId));

        if (!workflow.getEnabled()) {
            throw new IllegalArgumentException("Workflow is disabled: " + workflow.getName());
        }

        log.info("Triggering job for workflow: {} (Direct mode)", workflow.getName());

        // Create job
        Job job = new Job();
        job.setWorkflow(workflow);
        job.setStatus(JobStatus.PENDING);
        job.setScheduledAt(LocalDateTime.now());
        job.setRetryCount(0);
        job = jobRepository.save(job);

        // Parse workflow definition
        WorkflowDefinition definition = parseDefinition(workflow.getDefinition());

        // Compute execution order
        List<String> executionOrder = dagValidator.topologicalSort(definition);
        log.info("Execution order for job {}: {}", job.getId(), executionOrder);

        // Start job execution
        job.setStatus(JobStatus.RUNNING);
        job.setStartedAt(LocalDateTime.now());
        job = jobRepository.save(job);

        boolean allTasksSucceeded = true;
        List<TaskExecution> taskExecutions = new ArrayList<>();

        // Execute tasks in order (BLOCKING)
        for (String taskId : executionOrder) {
            TaskDefinition taskDef = definition.getTasks().get(taskId);

            // Create task execution record
            TaskExecution taskExecution = new TaskExecution();
            taskExecution.setJob(job);
            taskExecution.setTaskId(taskId);
            taskExecution.setStatus(TaskStatus.RUNNING);
            taskExecution.setAttempt(1);
            taskExecution.setStartedAt(LocalDateTime.now());
            taskExecution = taskExecutionRepository.save(taskExecution);

            log.info("Executing task '{}' for job {}", taskId, job.getId());

            // Find appropriate executor
            TaskExecutor executor = findExecutor(taskDef.getType());
            if (executor == null) {
                log.error("No executor found for task type: {}", taskDef.getType());
                taskExecution.setStatus(TaskStatus.FAILED);
                taskExecution.setErrorMessage("No executor found for type: " + taskDef.getType());
                taskExecution.setCompletedAt(LocalDateTime.now());
                taskExecutionRepository.save(taskExecution);
                allTasksSucceeded = false;
                break;
            }

            // Execute task
            TaskContext context = TaskContext.builder()
                    .jobId(job.getId())
                    .taskId(taskId)
                    .workflowName(workflow.getName())
                    .build();

            TaskResult result = executor.execute(context, taskDef);

            // Update task execution
            taskExecution.setCompletedAt(LocalDateTime.now());
            taskExecution.setExitCode(result.getExitCode());
            taskExecution.setOutput(result.getOutput());
            taskExecution.setErrorMessage(result.getErrorMessage());

            if (result.isSuccess()) {
                taskExecution.setStatus(TaskStatus.SUCCESS);
                log.info("Task '{}' completed successfully", taskId);
            } else {
                taskExecution.setStatus(TaskStatus.FAILED);
                log.error("Task '{}' failed: {}", taskId, result.getErrorMessage());
                allTasksSucceeded = false;
            }

            taskExecution = taskExecutionRepository.save(taskExecution);
            taskExecutions.add(taskExecution);

            // Stop if task failed
            if (!result.isSuccess()) {
                break;
            }
        }

        // Update job status with retry logic
        job.setCompletedAt(LocalDateTime.now());
        if (allTasksSucceeded) {
            job.setStatus(JobStatus.SUCCESS);
            log.info("Job {} completed successfully", job.getId());
            job = jobRepository.save(job);
        } else {
            // Check if we should retry
            if (job.getRetryCount() < job.getMaxRetries()) {
                log.warn("Job {} failed. Scheduling retry ({}/{})",
                        job.getId(), job.getRetryCount(), job.getMaxRetries());
                retryService.scheduleRetry(job);
            } else {
                job.setStatus(JobStatus.FAILED);
                log.error("Job {} failed after {} retries", job.getId(), job.getRetryCount());
                job = jobRepository.save(job);
            }
        }

        return buildJobResponse(job, taskExecutions, workflow.getName());
    }

    @Transactional
    public void executeJobDirect(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));

        Workflow workflow = job.getWorkflow();

        if (!workflow.getEnabled()) {
            throw new IllegalArgumentException("Cannot execute job for disabled workflow: " + workflow.getName());
        }

        log.info("Executing job: {} for workflow: {} (Direct mode)", jobId, workflow.getName());

        // Parse workflow definition
        WorkflowDefinition definition = parseDefinition(workflow.getDefinition());

        // Compute execution order
        List<String> executionOrder = dagValidator.topologicalSort(definition);
        log.info("Execution order for job {}: {}", jobId, executionOrder);

        // Start job execution
        job.setStatus(JobStatus.RUNNING);
        job.setStartedAt(LocalDateTime.now());
        job = jobRepository.save(job);

        boolean allTasksSucceeded = true;

        // Execute tasks in order (BLOCKING)
        for (String taskId : executionOrder) {
            TaskDefinition taskDef = definition.getTasks().get(taskId);

            // Create task execution record
            TaskExecution taskExecution = new TaskExecution();
            taskExecution.setJob(job);
            taskExecution.setTaskId(taskId);
            taskExecution.setStatus(TaskStatus.RUNNING);
            taskExecution.setAttempt(job.getRetryCount() + 1);
            taskExecution.setStartedAt(LocalDateTime.now());
            taskExecution = taskExecutionRepository.save(taskExecution);

            log.info("Executing task '{}' for job {}", taskId, jobId);

            // Find appropriate executor
            TaskExecutor executor = findExecutor(taskDef.getType());
            if (executor == null) {
                log.error("No executor found for task type: {}", taskDef.getType());
                taskExecution.setStatus(TaskStatus.FAILED);
                taskExecution.setErrorMessage("No executor found for type: " + taskDef.getType());
                taskExecution.setCompletedAt(LocalDateTime.now());
                taskExecutionRepository.save(taskExecution);
                allTasksSucceeded = false;
                break;
            }

            // Execute task
            TaskContext context = TaskContext.builder()
                    .jobId(jobId)
                    .taskId(taskId)
                    .workflowName(workflow.getName())
                    .build();

            TaskResult result = executor.execute(context, taskDef);

            // Update task execution
            taskExecution.setCompletedAt(LocalDateTime.now());
            taskExecution.setExitCode(result.getExitCode());
            taskExecution.setOutput(result.getOutput());
            taskExecution.setErrorMessage(result.getErrorMessage());

            if (result.isSuccess()) {
                taskExecution.setStatus(TaskStatus.SUCCESS);
                log.info("Task '{}' completed successfully", taskId);
            } else {
                taskExecution.setStatus(TaskStatus.FAILED);
                log.error("Task '{}' failed: {}", taskId, result.getErrorMessage());
                allTasksSucceeded = false;
            }

            taskExecution = taskExecutionRepository.save(taskExecution);

            // Stop if task failed
            if (!result.isSuccess()) {
                break;
            }
        }

        // Update job status with retry logic
        job.setCompletedAt(LocalDateTime.now());
        if (allTasksSucceeded) {
            job.setStatus(JobStatus.SUCCESS);
            log.info("Job {} completed successfully", jobId);
            jobRepository.save(job);
        } else {
            // Check if we should retry
            if (job.getRetryCount() < job.getMaxRetries()) {
                log.warn("Job {} failed. Scheduling retry ({}/{})",
                        jobId, job.getRetryCount(), job.getMaxRetries());
                retryService.scheduleRetry(job);
            } else {
                job.setStatus(JobStatus.FAILED);
                log.error("Job {} failed after {} retries", jobId, job.getRetryCount());
                jobRepository.save(job);
            }
        }
    }

    // ========== HELPER METHODS ==========

    private TaskExecutor findExecutor(String type) {
        return taskExecutors.stream()
                .filter(executor -> executor.supports(type))
                .findFirst()
                .orElse(null);
    }

    private WorkflowDefinition parseDefinition(String json) {
        try {
            return objectMapper.readValue(json, WorkflowDefinition.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse workflow definition", e);
        }
    }

    private JobResponse buildJobResponse(Job job, List<TaskExecution> taskExecutions, String workflowName) {
        JobResponse response = new JobResponse();
        response.setJobId(job.getId());
        response.setWorkflowId(job.getWorkflow().getId());
        response.setWorkflowName(workflowName);
        response.setStatus(job.getStatus());
        response.setScheduledAt(job.getScheduledAt());
        response.setStartedAt(job.getStartedAt());
        response.setCompletedAt(job.getCompletedAt());
        response.setRetryCount(job.getRetryCount());
        response.setCreatedAt(job.getCreatedAt());

        List<TaskExecutionResponse> taskResponses = new ArrayList<>();
        for (TaskExecution te : taskExecutions) {
            TaskExecutionResponse ter = new TaskExecutionResponse();
            ter.setId(te.getId());
            ter.setTaskId(te.getTaskId());
            ter.setStatus(te.getStatus());
            ter.setAttempt(te.getAttempt());
            ter.setStartedAt(te.getStartedAt());
            ter.setCompletedAt(te.getCompletedAt());
            ter.setExitCode(te.getExitCode());
            ter.setErrorMessage(te.getErrorMessage());
            ter.setOutput(te.getOutput());
            taskResponses.add(ter);
        }
        response.setTasks(taskResponses);

        return response;
    }

// ========== NEW: JOB MONITORING METHODS ==========

    public JobResponse getJobDetails(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found: " + jobId));

        List<TaskExecution> tasks = taskExecutionRepository.findByJobIdOrderByCreatedAt(jobId);

        return buildJobResponseWithTasks(job, tasks);
    }

    public List<JobResponse> listJobs(String status) {
        List<Job> jobs;

        if (status != null && !status.isEmpty()) {
            try {
                JobStatus jobStatus = JobStatus.valueOf(status.toUpperCase());
                jobs = jobRepository.findByStatus(jobStatus);
            } catch (IllegalArgumentException e) {
                log.warn("Invalid job status: {}", status);
                jobs = jobRepository.findAllByOrderByCreatedAtDesc();
            }
        } else {
            jobs = jobRepository.findAllByOrderByCreatedAtDesc();
        }

        return jobs.stream()
                .map(this::buildJobResponseWithTasks)
                .collect(java.util.stream.Collectors.toList());
    }

    public List<JobResponse> getJobsByWorkflow(UUID workflowId) {
        List<Job> jobs = jobRepository.findByWorkflowIdOrderByCreatedAtDesc(workflowId);
        return jobs.stream()
                .map(this::buildJobResponseWithTasks)
                .collect(java.util.stream.Collectors.toList());
    }

    private JobResponse buildJobResponseWithTasks(Job job) {
        List<TaskExecution> tasks = taskExecutionRepository.findByJobIdOrderByCreatedAt(job.getId());
        return buildJobResponseWithTasks(job, tasks);
    }

    private JobResponse buildJobResponseWithTasks(Job job, List<TaskExecution> taskExecutions) {
        JobResponse response = new JobResponse();
        response.setJobId(job.getId());
        response.setWorkflowId(job.getWorkflow().getId());
        response.setWorkflowName(job.getWorkflow().getName());
        response.setStatus(job.getStatus());
        response.setScheduledAt(job.getScheduledAt());
        response.setStartedAt(job.getStartedAt());
        response.setCompletedAt(job.getCompletedAt());
        response.setRetryCount(job.getRetryCount());
        response.setCreatedAt(job.getCreatedAt());

        List<TaskExecutionResponse> taskResponses = new ArrayList<>();
        for (TaskExecution te : taskExecutions) {
            TaskExecutionResponse ter = new TaskExecutionResponse();
            ter.setId(te.getId());
            ter.setTaskId(te.getTaskId());
            ter.setStatus(te.getStatus());
            ter.setAttempt(te.getAttempt());
            ter.setStartedAt(te.getStartedAt());
            ter.setCompletedAt(te.getCompletedAt());
            ter.setExitCode(te.getExitCode());
            ter.setErrorMessage(te.getErrorMessage());
            ter.setOutput(te.getOutput());
            taskResponses.add(ter);
        }
        response.setTasks(taskResponses);

        return response;
    }

}
