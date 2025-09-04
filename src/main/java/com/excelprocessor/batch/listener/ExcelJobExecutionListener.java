package com.excelprocessor.batch.listener;

import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class ExcelJobExecutionListener implements JobExecutionListener {

    @Override
    public void beforeJob(JobExecution jobExecution) {
        System.out.println("=================================");
        System.out.println("Excel Batch Job Starting...");
        System.out.println("Job ID: " + jobExecution.getJobId());
        System.out.println("Start Time: " + LocalDateTime.now());
        System.out.println("=================================");
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        LocalDateTime endTime = LocalDateTime.now();
        Duration duration = Duration.between(
                jobExecution.getStartTime(), 
                endTime
        );

        System.out.println("=================================");
        System.out.println("Excel Batch Job Completed!");
        System.out.println("Job ID: " + jobExecution.getJobId());
        System.out.println("Status: " + jobExecution.getStatus());
        System.out.println("End Time: " + endTime);
        System.out.println("Duration: " + duration.toMinutes() + " minutes " + 
                         (duration.getSeconds() % 60) + " seconds");
        
        if (jobExecution.getAllFailureExceptions().size() > 0) {
            System.out.println("Job completed with errors:");
            jobExecution.getAllFailureExceptions().forEach(throwable -> 
                System.err.println("  - " + throwable.getLocalizedMessage())
            );
        } else {
            System.out.println("Job completed successfully!");
        }
        System.out.println("=================================");
    }
}