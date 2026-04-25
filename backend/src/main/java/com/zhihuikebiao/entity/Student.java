package com.zhihuikebiao.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "student")
public class Student {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "student_id", unique = true, nullable = false, length = 20)
    private String studentId;
    
    @Column(name = "student_name", nullable = false, length = 50)
    private String studentName;
    
    @Column(name = "gender", length = 10)
    private String gender;
    
    @Column(name = "grade", length = 10)
    private String grade;
    
    @Column(name = "class_name", length = 50)
    private String className;
    
    @Column(name = "department", length = 100)
    private String department;
    
    @Column(name = "major", length = 100)
    private String major;
    
    @Column(name = "email", length = 100)
    private String email;
    
    @Column(name = "phone", length = 20)
    private String phone;
    
    @Column(name = "academic_performance_level")
    private Integer academicPerformanceLevel;
    
    @Column(name = "course_preference", length = 500)
    private String coursePreference;
    
    @Column(name = "is_active")
    private Boolean isActive;
    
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
        if (isActive == null) {
            isActive = true;
        }
    }
    
    @PreUpdate
    public void preUpdate() {
        updateTime = LocalDateTime.now();
    }
}
