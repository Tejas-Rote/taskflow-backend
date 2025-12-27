package com.taskflow.workflow_service.repository;

import com.taskflow.workflow_service.entity.Workflow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {

    Optional<Workflow> findByNameAndVersion(String name, Integer version);

    Page<Workflow> findByEnabledTrue(Pageable pageable);

    boolean existsByNameAndVersion(String name, Integer version);
}
