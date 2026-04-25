package com.zhihuikebiao.repository;

import com.zhihuikebiao.entity.CourseConflict;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseConflictRepository extends JpaRepository<CourseConflict, Long> {
    
    List<CourseConflict> findBySemester(String semester);
    
    @Query("SELECT cc FROM CourseConflict cc WHERE (cc.courseId1 = :courseId OR cc.courseId2 = :courseId) AND cc.semester = :semester")
    List<CourseConflict> findByCourseIdAndSemester(@Param("courseId") Long courseId, @Param("semester") String semester);
    
    @Query("SELECT cc FROM CourseConflict cc WHERE ((cc.courseId1 = :courseId1 AND cc.courseId2 = :courseId2) OR " +
           "(cc.courseId1 = :courseId2 AND cc.courseId2 = :courseId1)) AND cc.semester = :semester")
    Optional<CourseConflict> findByCoursePairAndSemester(@Param("courseId1") Long courseId1, 
                                                          @Param("courseId2") Long courseId2, 
                                                          @Param("semester") String semester);
    
    @Query("SELECT cc FROM CourseConflict cc WHERE cc.conflictProbability >= :threshold AND cc.semester = :semester ORDER BY cc.conflictProbability DESC")
    List<CourseConflict> findHighConflicts(@Param("threshold") java.math.BigDecimal threshold, @Param("semester") String semester);
}
