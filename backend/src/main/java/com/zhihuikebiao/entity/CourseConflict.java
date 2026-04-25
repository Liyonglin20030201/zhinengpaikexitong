package com.zhihuikebiao.entity;

import lombok.Data;
import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "course_conflict")
public class CourseConflict {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "course_id_1", nullable = false)
    private Long courseId1;
    
    @Column(name = "course_id_2", nullable = false)
    private Long courseId2;
    
    @Column(name = "conflict_probability", precision = 5, scale = 2)
    private BigDecimal conflictProbability;
    
    @Column(name = "time_conflict_score", precision = 5, scale = 2)
    private BigDecimal timeConflictScore;
    
    @Column(name = "difficulty_conflict_score", precision = 5, scale = 2)
    private BigDecimal difficultyConflictScore;
    
    @Column(name = "workload_conflict_score", precision = 5, scale = 2)
    private BigDecimal workloadConflictScore;
    
    @Column(name = "conflict_type", length = 50)
    private String conflictType;
    
    @Column(name = "conflict_description", length = 500)
    private String conflictDescription;
    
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
    }
    
    @PreUpdate
    public void preUpdate() {
        updateTime = LocalDateTime.now();
    }
}
