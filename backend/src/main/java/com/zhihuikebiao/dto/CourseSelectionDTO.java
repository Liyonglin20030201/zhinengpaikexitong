package com.zhihuikebiao.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class CourseSelectionDTO {
    private Long id;
    private Long studentId;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private String selectionStatus;
    private Integer priorityLevel;
    private BigDecimal studentPreferenceScore;
    private BigDecimal conflictRiskScore;
    private BigDecimal recommendationScore;
    private String semester;
}
