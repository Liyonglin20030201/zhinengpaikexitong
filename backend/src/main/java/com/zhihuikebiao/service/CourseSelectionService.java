package com.zhihuikebiao.service;

import com.zhihuikebiao.dto.CourseSelectionDTO;
import com.zhihuikebiao.entity.Course;
import com.zhihuikebiao.entity.CourseSelection;
import com.zhihuikebiao.repository.CourseRepository;
import com.zhihuikebiao.repository.CourseSelectionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CourseSelectionService {
    
    @Autowired
    private CourseSelectionRepository courseSelectionRepository;
    
    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private ConflictPredictionService conflictPredictionService;
    
    public List<CourseSelectionDTO> getSelectionsByStudent(Long studentId) {
        return courseSelectionRepository.findByStudentId(studentId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public List<CourseSelectionDTO> getSelectionsByStudentAndSemester(Long studentId, String semester) {
        return courseSelectionRepository.findByStudentIdAndSemester(studentId, semester).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public List<CourseSelectionDTO> getSelectionsByCourse(Long courseId) {
        return courseSelectionRepository.findByCourseId(courseId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public CourseSelectionDTO addSelection(Long studentId, Long courseId, String semester, Integer priorityLevel) {
        Optional<CourseSelection> existing = courseSelectionRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (existing.isPresent()) {
            throw new RuntimeException("已选择该课程");
        }
        
        Optional<Course> courseOpt = courseRepository.findById(courseId);
        if (!courseOpt.isPresent()) {
            throw new RuntimeException("课程不存在: " + courseId);
        }
        
        Course course = courseOpt.get();
        
        CourseSelection selection = new CourseSelection();
        selection.setStudentId(studentId);
        selection.setCourseId(courseId);
        selection.setSemester(semester);
        selection.setPriorityLevel(priorityLevel != null ? priorityLevel : 3);
        selection.setSelectionStatus("INTENTION");
        
        selection.setStudentPreferenceScore(calculatePreferenceScore(selection, course));
        
        CourseSelection savedSelection = courseSelectionRepository.save(selection);
        log.info("学生 {} 添加意向课程 {}", studentId, courseId);
        
        return convertToDTO(savedSelection);
    }
    
    @Transactional
    public void removeSelection(Long studentId, Long courseId) {
        Optional<CourseSelection> selectionOpt = courseSelectionRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (!selectionOpt.isPresent()) {
            throw new RuntimeException("未找到该选课记录");
        }
        
        courseSelectionRepository.delete(selectionOpt.get());
        log.info("学生 {} 移除课程 {}", studentId, courseId);
    }
    
    @Transactional
    public void updateSelectionStatus(Long studentId, Long courseId, String status) {
        Optional<CourseSelection> selectionOpt = courseSelectionRepository.findByStudentIdAndCourseId(studentId, courseId);
        if (!selectionOpt.isPresent()) {
            throw new RuntimeException("未找到该选课记录");
        }
        
        CourseSelection selection = selectionOpt.get();
        selection.setSelectionStatus(status);
        courseSelectionRepository.save(selection);
        
        log.info("学生 {} 选课 {} 状态更新为 {}", studentId, courseId, status);
    }
    
    @Transactional
    public void updateAllConflictRiskScores(Long studentId, String semester) {
        List<CourseSelection> selections = courseSelectionRepository.findByStudentIdAndSemester(studentId, semester);
        
        if (selections.size() < 2) {
            return;
        }
        
        List<Course> courses = selections.stream()
                .map(s -> courseRepository.findById(s.getCourseId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toList());
        
        for (CourseSelection selection : selections) {
            Course currentCourse = courses.stream()
                    .filter(c -> c.getId().equals(selection.getCourseId()))
                    .findFirst()
                    .orElse(null);
            
            if (currentCourse == null) {
                continue;
            }
            
            BigDecimal maxConflictRisk = BigDecimal.ZERO;
            for (Course otherCourse : courses) {
                if (!otherCourse.getId().equals(currentCourse.getId())) {
                    BigDecimal conflict = conflictPredictionService.predictConflictProbability(currentCourse, otherCourse);
                    if (conflict.compareTo(maxConflictRisk) > 0) {
                        maxConflictRisk = conflict;
                    }
                }
            }
            
            selection.setConflictRiskScore(maxConflictRisk);
            
            BigDecimal preferenceScore = selection.getStudentPreferenceScore() != null 
                    ? selection.getStudentPreferenceScore() : new BigDecimal("0.5");
            BigDecimal conflictFactor = BigDecimal.ONE.subtract(maxConflictRisk);
            BigDecimal recommendationScore = preferenceScore.multiply(new BigDecimal("0.6"))
                    .add(conflictFactor.multiply(new BigDecimal("0.4")));
            selection.setRecommendationScore(recommendationScore);
            
            courseSelectionRepository.save(selection);
        }
        
        log.info("已更新学生 {} 所有选课的冲突风险评分", studentId);
    }
    
    private BigDecimal calculatePreferenceScore(CourseSelection selection, Course course) {
        BigDecimal score = new BigDecimal("0.5");
        
        if (selection.getPriorityLevel() != null) {
            BigDecimal priorityFactor = new BigDecimal(5 - selection.getPriorityLevel())
                    .divide(new BigDecimal("4"), 2, java.math.RoundingMode.HALF_UP);
            score = score.add(priorityFactor.multiply(new BigDecimal("0.3")));
        }
        
        if (course.getIsCoreCourse() != null && course.getIsCoreCourse()) {
            score = score.add(new BigDecimal("0.2"));
        }
        
        return score.min(BigDecimal.ONE);
    }
    
    private CourseSelectionDTO convertToDTO(CourseSelection selection) {
        CourseSelectionDTO dto = new CourseSelectionDTO();
        dto.setId(selection.getId());
        dto.setStudentId(selection.getStudentId());
        dto.setCourseId(selection.getCourseId());
        dto.setSelectionStatus(selection.getSelectionStatus());
        dto.setPriorityLevel(selection.getPriorityLevel());
        dto.setStudentPreferenceScore(selection.getStudentPreferenceScore());
        dto.setConflictRiskScore(selection.getConflictRiskScore());
        dto.setRecommendationScore(selection.getRecommendationScore());
        dto.setSemester(selection.getSemester());
        
        courseRepository.findById(selection.getCourseId()).ifPresent(course -> {
            dto.setCourseCode(course.getCourseCode());
            dto.setCourseName(course.getCourseName());
        });
        
        return dto;
    }
}
