package com.taskflow.workflow_service.repository;

import com.taskflow.workflow_service.entity.Job;
import com.taskflow.workflow_service.entity.TaskExecution;
import com.taskflow.workflow_service.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskExecutionRepository extends JpaRepository<TaskExecution, UUID> {

    List<TaskExecution> findByJobIdOrderByCreatedAt(UUID jobId);

    Optional<TaskExecution> findByJobIdAndTaskId(UUID jobId, String taskId);

    // NEW: Find by Job entity and taskId
    Optional<TaskExecution> findByJobAndTaskId(Job job, String taskId);

    List<TaskExecution> findByJobIdAndStatus(UUID jobId, TaskStatus status);
}
