package com.excelprocessor.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
class ExcelFileRegistryTest {

    private ExcelFileRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new ExcelFileRegistry();
    }

    @Test
    void testGetConfigurationForKnownFile() {
        // Test getting configuration for a known file
        FileConfiguration config = registry.getConfiguration("sales_report.xlsx");
        assertNotNull(config);
    }

    @Test
    void testGetConfigurationForUnknownFile() {
        // Test getting configuration for unknown file should return default
        FileConfiguration config = registry.getConfiguration("unknown_file.xlsx");
        assertNotNull(config);
        assertEquals("default", config.getFileName());
    }
}
