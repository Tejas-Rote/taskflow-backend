package com.taskflow.workflow_service.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "jobs",
        indexes = {
                @Index(columnList = "workflow_id,created_at"),
                @Index(columnList = "status,created_at"),
                @Index(columnList = "scheduled_at"),
                @Index(columnList = "status,next_retry_at")  // NEW: Index for retry queries
        }
)
@Data
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "workflow_id", nullable = false)
    private Workflow workflow;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status;

    private LocalDateTime scheduledAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    @Column(nullable = false)
    private Integer retryCount = 0;

    // NEW: Phase 2 retry fields
    private LocalDateTime nextRetryAt;

    @Column(nullable = false)
    private Integer maxRetries = 3;  // Default max retries

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp  // NEW: Track when job was last updated
    private LocalDateTime updatedAt;
}
