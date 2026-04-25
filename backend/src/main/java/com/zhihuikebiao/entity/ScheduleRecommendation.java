package com.zhihuikebiao.entity;

import lombok.Data;
import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "schedule_recommendation")
public class ScheduleRecommendation {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "student_id", nullable = false)
    private Long studentId;
    
    @Column(name = "recommendation_name", length = 100)
    private String recommendationName;
    
    @Column(name = "total_credits", precision = 5, scale = 1)
    private BigDecimal totalCredits;
    
    @Column(name = "total_conflict_score", precision = 10, scale = 2)
    private BigDecimal totalConflictScore;
    
    @Column(name = "average_difficulty", precision = 5, scale = 2)
    private BigDecimal averageDifficulty;
    
    @Column(name = "workload_balance_score", precision = 5, scale = 2)
    private BigDecimal workloadBalanceScore;
    
    @Column(name = "recommendation_score", precision = 5, scale = 2)
    private BigDecimal recommendationScore;
    
    @Column(name = "selected_courses", length = 2000)
    private String selectedCourses;
    
    @Column(name = "schedule_data", length = 4000)
    private String scheduleData;
    
    @Column(name = "semester", length = 20)
    private String semester;
    
    @Column(name = "is_approved")
    private Boolean isApproved;
    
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
        if (isApproved == null) {
            isApproved = false;
        }
    }
    
    @PreUpdate
    public void preUpdate() {
        updateTime = LocalDateTime.now();
    }
}
