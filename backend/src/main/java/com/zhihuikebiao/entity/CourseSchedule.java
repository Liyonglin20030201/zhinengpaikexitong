package com.zhihuikebiao.entity;

import lombok.Data;
import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "course_schedule")
public class CourseSchedule {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "course_id", nullable = false)
    private Long courseId;
    
    @Column(name = "day_of_week", nullable = false)
    private Integer dayOfWeek;
    
    @Column(name = "start_period", nullable = false)
    private Integer startPeriod;
    
    @Column(name = "end_period", nullable = false)
    private Integer endPeriod;
    
    @Column(name = "classroom", length = 50)
    private String classroom;
    
    @Column(name = "semester", length = 20)
    private String semester;
    
    @Column(name = "week_type", length = 20)
    private String weekType;
    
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
        if (weekType == null) {
            weekType = "ALL";
        }
    }
    
    @PreUpdate
    public void preUpdate() {
        updateTime = LocalDateTime.now();
    }
}
