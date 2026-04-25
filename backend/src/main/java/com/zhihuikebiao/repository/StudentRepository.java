package com.zhihuikebiao.repository;

import com.zhihuikebiao.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
    
    Optional<Student> findByStudentId(String studentId);
    
    List<Student> findByDepartment(String department);
    
    List<Student> findByGrade(String grade);
    
    List<Student> findByMajor(String major);
    
    @Query("SELECT s FROM Student s WHERE s.department = :department AND s.grade = :grade")
    List<Student> findByDepartmentAndGrade(@Param("department") String department, @Param("grade") String grade);
    
    @Query("SELECT s FROM Student s WHERE s.studentName LIKE %:keyword% OR s.studentId LIKE %:keyword%")
    List<Student> searchByKeyword(@Param("keyword") String keyword);
}
