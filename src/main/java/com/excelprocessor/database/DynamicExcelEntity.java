package com.excelprocessor.database;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "dynamic_excel_data")
@Data
@NoArgsConstructor
public class DynamicExcelEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "table_name", nullable = false)
    private String tableName;
    
    @Column(name = "row_number")
    private Integer rowNumber;
    
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "dynamic_excel_column_data", joinColumns = @JoinColumn(name = "entity_id"))
    @MapKeyColumn(name = "column_name")
    @Column(name = "column_value", columnDefinition = "TEXT")
    private Map<String, String> columnData = new HashMap<>();
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}