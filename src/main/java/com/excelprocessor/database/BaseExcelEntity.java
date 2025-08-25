package com.excelprocessor.database;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@MappedSuperclass
@Data
@NoArgsConstructor
public abstract class BaseExcelEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "file_name")
    private String fileName;
    
    @Column(name = "row_number")
    private Integer rowNumber;
    
    @Column(name = "processed_at")
    private LocalDateTime processedAt = LocalDateTime.now();
}
