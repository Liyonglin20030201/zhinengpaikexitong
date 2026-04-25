package com.zhihuikebiao.repository;

import com.zhihuikebiao.entity.CourseSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseScheduleRepository extends JpaRepository<CourseSchedule, Long> {
    
    List<CourseSchedule> findByCourseId(Long courseId);
    
    List<CourseSchedule> findBySemester(String semester);
    
    @Query("SELECT cs FROM CourseSchedule cs WHERE cs.courseId = :courseId AND cs.semester = :semester")
    List<CourseSchedule> findByCourseIdAndSemester(@Param("courseId") Long courseId, @Param("semester") String semester);
    
    @Query("SELECT cs FROM CourseSchedule cs WHERE cs.dayOfWeek = :dayOfWeek AND cs.semester = :semester")
    List<CourseSchedule> findByDayOfWeekAndSemester(@Param("dayOfWeek") Integer dayOfWeek, @Param("semester") String semester);
    
    @Query("SELECT cs FROM CourseSchedule cs WHERE cs.dayOfWeek = :dayOfWeek AND " +
           "((cs.startPeriod <= :endPeriod AND cs.endPeriod >= :startPeriod))")
    List<CourseSchedule> findConflictingSchedules(@Param("dayOfWeek") Integer dayOfWeek,
                                                    @Param("startPeriod") Integer startPeriod,
                                                    @Param("endPeriod") Integer endPeriod);
}
