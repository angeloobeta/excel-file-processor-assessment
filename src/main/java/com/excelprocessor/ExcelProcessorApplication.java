package com.excelprocessor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.excelprocessor.processor.ExcelProcessor;
import com.excelprocessor.config.ExcelFileRegistry;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

@SpringBootApplication
@EnableScheduling
public class ExcelProcessorApplication implements CommandLineRunner {

    @Autowired
    private ExcelProcessor excelProcessor;

    @Autowired
    private ExcelFileRegistry fileRegistry;

    public static void main(String[] args) {
        ApplicationContext context = SpringApplication.run(ExcelProcessorApplication.class, args);
        System.out.println("Excel File Processor started successfully!");
    }

    @Override
    public void run(String... args) throws Exception {
        System.out.println("=================================");
        System.out.println("Excel File Processor Starting...");
        System.out.println("=================================");
        
        // Process files in input directory
        processInputFiles();
        
        System.out.println("Processing completed successfully!");
    }

    private void processInputFiles() throws Exception {
        String inputDirectory = "input-files";
        Path inputPath = Paths.get(inputDirectory);
        
        if (!Files.exists(inputPath)) {
            System.out.println("Input directory not found: " + inputDirectory);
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

        System.out.println("Found " + excelFiles.size() + " Excel files to process");

        for (File file : excelFiles) {
            try {
                System.out.println("Processing: " + file.getName());
                excelProcessor.processFile(file);
                System.out.println("Successfully processed: " + file.getName());
            } catch (Exception e) {
                System.err.println("Error processing file " + file.getName() + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}
