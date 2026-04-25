package com.zhihuikebiao.entity;

import lombok.Data;
import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "course")
public class Course {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "course_code", unique = true, nullable = false, length = 50)
    private String courseCode;
    
    @Column(name = "course_name", nullable = false, length = 100)
    private String courseName;
    
    @Column(name = "credit", nullable = false, precision = 3, scale = 1)
    private BigDecimal credit;
    
    @Column(name = "total_hours", nullable = false)
    private Integer totalHours;
    
    @Column(name = "teacher_name", length = 50)
    private String teacherName;
    
    @Column(name = "department", length = 100)
    private String department;
    
    @Column(name = "course_type", length = 20)
    private String courseType;
    
    @Column(name = "difficulty_level")
    private Integer difficultyLevel;
    
    @Column(name = "difficulty_description", length = 500)
    private String difficultyDescription;
    
    @Column(name = "workload_factor", precision = 5, scale = 2)
    private BigDecimal workloadFactor;
    
    @Column(name = "is_core_course")
    private Boolean isCoreCourse;
    
    @Column(name = "prerequisite_courses", length = 500)
    private String prerequisiteCourses;
    
    @Column(name = "semester", length = 20)
    private String semester;
    
    @Column(name = "max_students")
    private Integer maxStudents;
    
    @Column(name = "enrolled_students")
    private Integer enrolledStudents;
    
    @Column(name = "create_time")
    private LocalDateTime createTime;
    
    @Column(name = "update_time")
    private LocalDateTime updateTime;
    
    @PrePersist
    public void prePersist() {
        if (createTime == null) {
            createTime = LocalDateTime.now();
        }
        if (updateTime == null) {
            updateTime = LocalDateTime.now();
        }
        if (enrolledStudents == null) {
            enrolledStudents = 0;
        }
        if (workloadFactor == null) {
            workloadFactor = BigDecimal.ONE;
        }
    }
    
    @PreUpdate
    public void preUpdate() {
        updateTime = LocalDateTime.now();
    }
}
