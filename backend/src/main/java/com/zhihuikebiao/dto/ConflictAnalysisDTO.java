package com.zhihuikebiao.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ConflictAnalysisDTO {
    private Long courseId1;
    private String courseCode1;
    private String courseName1;
    private Long courseId2;
    private String courseCode2;
    private String courseName2;
    private BigDecimal conflictProbability;
    private BigDecimal timeConflictScore;
    private BigDecimal difficultyConflictScore;
    private BigDecimal workloadConflictScore;
    private String conflictType;
    private String conflictDescription;
    private String suggestion;
}
