package com.zhihuikebiao.dto;

import lombok.Data;

@Data
public class StudentDTO {
    private Long id;
    private String studentId;
    private String studentName;
    private String gender;
    private String grade;
    private String className;
    private String department;
    private String major;
    private String email;
    private String phone;
    private Integer academicPerformanceLevel;
    private String coursePreference;
    private Boolean isActive;
}
