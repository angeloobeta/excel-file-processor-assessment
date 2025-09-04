package com.excelprocessor.batch;

import com.excelprocessor.batch.listener.ExcelJobExecutionListener;
import com.excelprocessor.batch.processor.ExcelRowProcessor;
import com.excelprocessor.batch.reader.ExcelItemReader;
import com.excelprocessor.batch.writer.ExcelItemWriter;
import com.excelprocessor.model.ExcelRowData;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class ExcelBatchJobConfig {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ExcelItemReader excelItemReader;

    @Autowired
    private ExcelRowProcessor excelRowProcessor;

    @Autowired
    private ExcelItemWriter excelItemWriter;

    @Autowired
    private ExcelJobExecutionListener jobExecutionListener;

    @Bean
    public Job processExcelJob() {
        return new JobBuilder("processExcelJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .listener(jobExecutionListener)
                .start(processExcelStep())
                .build();
    }

    @Bean
    public Step processExcelStep() {
        return new StepBuilder("processExcelStep", jobRepository)
                .<ExcelRowData, ExcelRowData>chunk(1000, transactionManager)
                .reader(excelItemReader)
                .processor(excelRowProcessor)
                .writer(excelItemWriter)
                .faultTolerant()
                .skipLimit(100)
                .skip(Exception.class)
                .build();
    }
}