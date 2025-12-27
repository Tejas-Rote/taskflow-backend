package com.taskflow.workflow_service.repository;

import com.taskflow.workflow_service.entity.Job;
import com.taskflow.workflow_service.entity.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<Job, UUID> {

    Page<Job> findByWorkflowId(UUID workflowId, Pageable pageable);

    Page<Job> findByStatus(JobStatus status, Pageable pageable);

    List<Job> findByWorkflowIdOrderByCreatedAtDesc(UUID workflowId);

    // NEW: Find jobs ready for retry
    List<Job> findByStatusAndNextRetryAtLessThanEqual(JobStatus status, LocalDateTime now);

    // NEW: Find jobs by status
    List<Job> findByStatus(JobStatus status);

    // NEW: Find all jobs ordered by creation time (newest first)
    List<Job> findAllByOrderByCreatedAtDesc();

    // NEW: Count jobs for a workflow (useful for testing)
    long countByWorkflowId(UUID workflowId);
}
