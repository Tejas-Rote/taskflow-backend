package com.taskflow.workflow_service.service;

import com.taskflow.workflow_service.entity.Job;
import com.taskflow.workflow_service.entity.JobStatus;
import com.taskflow.workflow_service.repository.JobRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class RetryService {

    private final JobRepository jobRepository;
    private final JobExecutionService jobExecutionService;

    // Use @Lazy to break circular dependency
    public RetryService(JobRepository jobRepository,
                        @Lazy JobExecutionService jobExecutionService) {
        this.jobRepository = jobRepository;
        this.jobExecutionService = jobExecutionService;
    }

    /**
     * Runs every 10 seconds to check for jobs ready to retry
     */
    @Scheduled(fixedDelay = 10000)
    @Transactional
    public void checkAndRetryFailedJobs() {
        LocalDateTime now = LocalDateTime.now();

        // Find jobs ready for retry
        List<Job> retryableJobs = jobRepository
                .findByStatusAndNextRetryAtLessThanEqual(JobStatus.RETRY, now);

        if (retryableJobs.isEmpty()) {
            log.debug("No jobs ready for retry at {}", now);
            return;
        }

        log.info("Found {} job(s) ready for retry", retryableJobs.size());

        for (Job job : retryableJobs) {
            try {
                retryJob(job);
            } catch (Exception e) {
                log.error("Failed to retry job: {}", job.getId(), e);
            }
        }
    }

    private void retryJob(Job job) {
        if (job.getRetryCount() >= job.getMaxRetries()) {
            // Max retries exceeded
            log.warn("Job {} exceeded max retries ({}/{}). Marking as FAILED.",
                    job.getId(), job.getRetryCount(), job.getMaxRetries());
            job.setStatus(JobStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
            return;
        }

        // Increment retry count
        job.setRetryCount(job.getRetryCount() + 1);
        log.info("Retrying job: {} (attempt {}/{})",
                job.getId(), job.getRetryCount(), job.getMaxRetries());

        // Reset status to PENDING for execution
        job.setStatus(JobStatus.PENDING);
        job.setNextRetryAt(null);
        jobRepository.save(job);

        try {
            // Execute the job
            jobExecutionService.executeJob(job.getId());
            log.info("Retry succeeded for job: {}", job.getId());
        } catch (Exception e) {
            log.error("Retry failed for job: {}", job.getId(), e);
            // scheduleRetry will be called by executeJob if it fails
        }
    }

    /**
     * Schedule a job for retry with exponential backoff
     */
    public void scheduleRetry(Job job) {
        if (job.getRetryCount() >= job.getMaxRetries()) {
            log.warn("Job {} exceeded max retries. Marking as FAILED.", job.getId());
            job.setStatus(JobStatus.FAILED);
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
            return;
        }

        // Calculate exponential backoff: 2^retryCount seconds
        int delaySeconds = (int) Math.pow(2, job.getRetryCount());

        // Cap at 5 minutes (300 seconds)
        delaySeconds = Math.min(delaySeconds, 300);

        LocalDateTime nextRetryAt = LocalDateTime.now().plusSeconds(delaySeconds);

        job.setStatus(JobStatus.RETRY);
        job.setNextRetryAt(nextRetryAt);
        jobRepository.save(job);

        log.info("Job {} scheduled for retry in {} seconds at {}",
                job.getId(), delaySeconds, nextRetryAt);
    }
}
