package com.taskflow.workflow_service.service;

import com.taskflow.workflow_service.entity.Job;
import com.taskflow.workflow_service.entity.JobStatus;
import com.taskflow.workflow_service.entity.Schedule;
import com.taskflow.workflow_service.entity.Workflow;
import com.taskflow.workflow_service.repository.JobRepository;
import com.taskflow.workflow_service.repository.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SchedulerService {

    private final ScheduleRepository scheduleRepository;
    private final JobRepository jobRepository;
    private final JobExecutionService jobExecutionService;

    /**
     * Runs every 5 seconds to check for due schedules
     */
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void checkAndExecuteSchedules() {
        LocalDateTime now = LocalDateTime.now();

        // Find all active schedules that are due
        List<Schedule> dueSchedules = scheduleRepository
                .findByIsActiveTrueAndNextRunAtLessThanEqual(now);

        if (dueSchedules.isEmpty()) {
            log.debug("No due schedules found at {}", now);
            return;
        }

        log.info("Found {} due schedule(s) to execute", dueSchedules.size());

        for (Schedule schedule : dueSchedules) {
            try {
                executeScheduledWorkflow(schedule);
            } catch (Exception e) {
                log.error("Failed to execute scheduled workflow: {} [{}]",
                        schedule.getWorkflow().getName(),
                        schedule.getId(),
                        e);
            }
        }
    }

    private void executeScheduledWorkflow(Schedule schedule) {
        Workflow workflow = schedule.getWorkflow();

        log.info("Executing scheduled workflow: {} [{}]",
                workflow.getName(),
                workflow.getId());

        try {
            // Create job
            Job job = new Job();
            job.setWorkflow(workflow);
            job.setStatus(JobStatus.PENDING);
            job.setScheduledAt(LocalDateTime.now());
            job.setRetryCount(0);
            job.setMaxRetries(3); // Default, can be made configurable per schedule

            Job savedJob = jobRepository.save(job);
            log.info("Created job: {} for workflow: {}", savedJob.getId(), workflow.getName());

            // Execute job asynchronously (in same thread for Phase 2)
            jobExecutionService.executeJob(savedJob.getId());

            // Update schedule's last run and calculate next run
            schedule.setLastRunAt(LocalDateTime.now());
            schedule.setNextRunAt(calculateNextRun(schedule));
            scheduleRepository.save(schedule);

            log.info("Updated schedule: {}, next run at: {}",
                    schedule.getId(),
                    schedule.getNextRunAt());

        } catch (Exception e) {
            log.error("Error executing scheduled workflow: {}", workflow.getName(), e);
            throw e;
        }
    }

    private LocalDateTime calculateNextRun(Schedule schedule) {
        try {
            CronExpression cron = CronExpression.parse(schedule.getCronExpression());
            ZonedDateTime now = ZonedDateTime.now(ZoneId.of(schedule.getTimezone()));
            ZonedDateTime next = cron.next(now);

            if (next == null) {
                log.warn("CRON expression has no next execution time: {}", schedule.getCronExpression());
                return LocalDateTime.now().plusYears(100); // Far future
            }

            return next.toLocalDateTime();
        } catch (Exception e) {
            log.error("Failed to calculate next run time for schedule: {}", schedule.getId(), e);
            return LocalDateTime.now().plusMinutes(5); // Default fallback: 5 minutes
        }
    }
}
