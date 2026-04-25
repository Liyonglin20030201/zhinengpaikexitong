package com.zhihuikebiao.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class CourseDTO {
    private Long id;
    private String courseCode;
    private String courseName;
    private BigDecimal credit;
    private Integer totalHours;
    private String teacherName;
    private String department;
    private String courseType;
    private Integer difficultyLevel;
    private String difficultyDescription;
    private BigDecimal workloadFactor;
    private Boolean isCoreCourse;
    private String prerequisiteCourses;
    private String semester;
    private Integer maxStudents;
    private Integer enrolledStudents;
}
