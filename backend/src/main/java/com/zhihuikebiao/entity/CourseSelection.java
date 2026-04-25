package com.zhihuikebiao.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "course_selection", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_id", "course_id"})
})
public class CourseSelection {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "student_id", nullable = false)
    private Long studentId;
    
    @Column(name = "course_id", nullable = false)
    private Long courseId;
    
    @Column(name = "selection_status", length = 20)
    private String selectionStatus;
    
    @Column(name = "priority_level")
    private Integer priorityLevel;
    
    @Column(name = "student_preference_score", precision = 5, scale = 2)
    private java.math.BigDecimal studentPreferenceScore;
    
    @Column(name = "conflict_risk_score", precision = 5, scale = 2)
    private java.math.BigDecimal conflictRiskScore;
    
    @Column(name = "recommendation_score", precision = 5, scale = 2)
    private java.math.BigDecimal recommendationScore;
    
    @Column(name = "semester", length = 20)
    private String semester;
    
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
        if (selectionStatus == null) {
            selectionStatus = "INTENTION";
        }
        if (priorityLevel == null) {
            priorityLevel = 3;
        }
    }
    
    @PreUpdate
    public void preUpdate() {
        updateTime = LocalDateTime.now();
    }
}
