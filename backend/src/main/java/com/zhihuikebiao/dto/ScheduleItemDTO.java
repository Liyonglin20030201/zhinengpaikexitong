package com.zhihuikebiao.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ScheduleItemDTO {
    private Long courseId;
    private String courseCode;
    private String courseName;
    private String teacherName;
    private String classroom;
    private Integer dayOfWeek;
    private Integer startPeriod;
    private Integer endPeriod;
    private Integer difficultyLevel;
    private BigDecimal workloadFactor;
    private String color;
    private String weekType;
}
