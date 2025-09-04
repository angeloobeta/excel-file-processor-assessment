package com.excelprocessor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

@SpringBootApplication
//@EnableScheduling
public class ExcelProcessorApplication implements CommandLineRunner {

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    private Job processExcelJob;

    public static void main(String[] args) {
        ApplicationContext context = SpringApplication.run(ExcelProcessorApplication.class, args);
        System.out.println("Excel File Processor started successfully!");
    }

    @Override
    public void run(String... args) throws Exception {
        // Check if input directory exists and has files
        String inputDirectory = "input-files";
        Path inputPath = Paths.get(inputDirectory);
        
        if (!Files.exists(inputPath)) {
            System.out.println("Input directory not found: " + inputDirectory);
            System.out.println("Please create the directory and add Excel files to process.");
            return;
        }

        List<File> excelFiles = Files.list(inputPath)
            .filter(path -> {
                String fileName = path.getFileName().toString().toLowerCase();
                return fileName.endsWith(".xlsx") || fileName.endsWith(".xls");
            })
            .map(Path::toFile)
            .collect(Collectors.toList());

        if (excelFiles.isEmpty()) {
            System.out.println("No Excel files found in input directory");
            return;
        }

        System.out.println("Found " + excelFiles.size() + " Excel files to process using Spring Batch");

        // Launch the batch job
        try {
            JobParameters jobParameters = new JobParametersBuilder()
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();
            
            jobLauncher.run(processExcelJob, jobParameters);
            
        } catch (Exception e) {
            System.err.println("Error running batch job: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
}
