package com.taskflow.workflow_service.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "schedules",
        uniqueConstraints = @UniqueConstraint(columnNames = "workflow_id"),
        indexes = {
                @Index(columnList = "is_active,next_run_at")  // NEW: Index for scheduler queries
        }
)
@Data
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne
    @JoinColumn(name = "workflow_id", nullable = false)
    private Workflow workflow;

    @Column(nullable = false)  // NEW: Make it required
    private String cronExpression;

    @Column(nullable = false)  // NEW: Make it required
    private String timezone;

    @Column(nullable = false)  // NEW: Make it required
    private LocalDateTime nextRunAt;

    @Column(nullable = false)
    private Boolean isActive = true;

    private LocalDateTime lastRunAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp  // NEW: Track when schedule was last updated
    private LocalDateTime updatedAt;
}
