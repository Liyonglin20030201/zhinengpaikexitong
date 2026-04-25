package com.zhihuikebiao.repository;

import com.zhihuikebiao.entity.ScheduleRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScheduleRecommendationRepository extends JpaRepository<ScheduleRecommendation, Long> {
    
    List<ScheduleRecommendation> findByStudentId(Long studentId);
    
    List<ScheduleRecommendation> findByStudentIdAndSemester(Long studentId, String semester);
    
    @Query("SELECT sr FROM ScheduleRecommendation sr WHERE sr.studentId = :studentId AND sr.semester = :semester ORDER BY sr.recommendationScore DESC")
    List<ScheduleRecommendation> findTopRecommendations(@Param("studentId") Long studentId, @Param("semester") String semester);
    
    @Query("SELECT sr FROM ScheduleRecommendation sr WHERE sr.isApproved = :isApproved AND sr.semester = :semester")
    List<ScheduleRecommendation> findByApprovedStatusAndSemester(@Param("isApproved") Boolean isApproved, @Param("semester") String semester);
}
