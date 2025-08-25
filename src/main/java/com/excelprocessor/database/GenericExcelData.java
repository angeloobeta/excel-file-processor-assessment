package com.excelprocessor.database;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "generic_excel_data")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class GenericExcelData extends BaseExcelEntity {
    
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "excel_data_values", joinColumns = @JoinColumn(name = "entity_id"))
    @MapKeyColumn(name = "column_name")
    @Column(name = "column_value", columnDefinition = "TEXT")
    private Map<String, String> dataValues = new HashMap<>();
    
    @Column(name = "table_name")
    private String tableName;

    public GenericExcelData(String fileName, Integer rowNumber, String tableName) {
        this.setFileName(fileName);
        this.setRowNumber(rowNumber);
        this.tableName = tableName;
    }

    // Utility methods
    public void addData(String key, Object value) {
        this.dataValues.put(key, value != null ? value.toString() : null);
    }

    public String getData(String key) {
        return this.dataValues.get(key);
    }

    public boolean hasData(String key) {
        return this.dataValues.containsKey(key);
    }
}
