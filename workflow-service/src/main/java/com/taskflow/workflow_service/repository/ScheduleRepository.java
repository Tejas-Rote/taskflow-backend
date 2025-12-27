package com.taskflow.workflow_service.repository;

import com.taskflow.workflow_service.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, UUID> {

    Optional<Schedule> findByWorkflowId(UUID workflowId);

    boolean existsByWorkflowId(UUID workflowId);

    // NEW: Find all active schedules that are due to run
    List<Schedule> findByIsActiveTrueAndNextRunAtLessThanEqual(LocalDateTime now);
}
