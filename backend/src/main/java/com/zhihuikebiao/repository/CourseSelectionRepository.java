package com.zhihuikebiao.repository;

import com.zhihuikebiao.entity.CourseSelection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseSelectionRepository extends JpaRepository<CourseSelection, Long> {
    
    List<CourseSelection> findByStudentId(Long studentId);
    
    List<CourseSelection> findByCourseId(Long courseId);
    
    List<CourseSelection> findByStudentIdAndSemester(Long studentId, String semester);
    
    Optional<CourseSelection> findByStudentIdAndCourseId(Long studentId, Long courseId);
    
    @Query("SELECT cs FROM CourseSelection cs WHERE cs.studentId = :studentId AND cs.selectionStatus = :status")
    List<CourseSelection> findByStudentIdAndStatus(@Param("studentId") Long studentId, @Param("status") String status);
    
    @Query("SELECT cs FROM CourseSelection cs WHERE cs.courseId = :courseId AND cs.selectionStatus = :status")
    List<CourseSelection> findByCourseIdAndStatus(@Param("courseId") Long courseId, @Param("status") String status);
    
    @Query("SELECT COUNT(cs) FROM CourseSelection cs WHERE cs.courseId = :courseId AND cs.selectionStatus = 'SELECTED'")
    Long countSelectedStudentsByCourseId(@Param("courseId") Long courseId);
}
