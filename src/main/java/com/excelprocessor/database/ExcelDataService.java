package com.excelprocessor.database;

import com.excelprocessor.config.ColumnMapping;
import com.excelprocessor.config.FileConfiguration;
import com.excelprocessor.model.ExcelRow;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ExcelDataService {

    @Autowired
    private GenericExcelDataRepository genericRepository;

    public int saveExcelData(String tableName, List<ExcelRow> rows, FileConfiguration config) {
        if (rows.isEmpty()) {
            return 0;
        }

        int savedCount = 0;
        
        try {
            for (ExcelRow row : rows) {
                if (!"PROCESSED".equals(row.getStatus())) {
                    continue; // Skip rows with errors
                }

                GenericExcelData entity = new GenericExcelData(row.getFileName(), row.getRowNumber(), tableName);
                
                // Copy all data as key-value pairs
                for (ColumnMapping mapping : config.getColumnMappings()) {
                    Object value = row.getData(mapping.getDbColumn());
                    entity.addData(mapping.getDbColumn(), value);
                }
                
                genericRepository.save(entity);
                savedCount++;
            }
            
            return savedCount;
            
        } catch (Exception e) {
            System.err.println("Error saving data to " + tableName + ": " + e.getMessage());
            throw new RuntimeException("Failed to save data", e);
        }
    }
}
