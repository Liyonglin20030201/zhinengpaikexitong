package com.zhihuikebiao.repository;

import com.zhihuikebiao.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    
    Optional<Course> findByCourseCode(String courseCode);
    
    List<Course> findByDepartment(String department);
    
    List<Course> findBySemester(String semester);
    
    List<Course> findByIsCoreCourse(Boolean isCoreCourse);
    
    @Query("SELECT c FROM Course c WHERE c.difficultyLevel >= :level")
    List<Course> findByDifficultyLevelGreaterThanEqual(@Param("level") Integer level);
    
    @Query("SELECT c FROM Course c WHERE c.semester = :semester AND c.department = :department")
    List<Course> findBySemesterAndDepartment(@Param("semester") String semester, @Param("department") String department);
    
    @Query("SELECT c FROM Course c WHERE c.courseName LIKE %:keyword% OR c.courseCode LIKE %:keyword%")
    List<Course> searchByKeyword(@Param("keyword") String keyword);
}
