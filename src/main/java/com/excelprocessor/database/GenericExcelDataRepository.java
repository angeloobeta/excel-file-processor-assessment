package com.excelprocessor.database;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GenericExcelDataRepository extends JpaRepository<GenericExcelData, Long> {
    
    List<GenericExcelData> findByFileName(String fileName);
    
    List<GenericExcelData> findByTableName(String tableName);
    
    @Query("SELECT COUNT(g) FROM GenericExcelData g WHERE g.fileName = :fileName")
    long countByFileName(@Param("fileName") String fileName);
    
    @Query("SELECT DISTINCT g.tableName FROM GenericExcelData g")
    List<String> findDistinctTableNames();
}
