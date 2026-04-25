package com.zhihuikebiao.service;

import com.zhihuikebiao.dto.CourseDTO;
import com.zhihuikebiao.entity.Course;
import com.zhihuikebiao.repository.CourseRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CourseService {
    
    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private CourseDifficultyPredictionService difficultyPredictionService;
    
    public List<CourseDTO> getAllCourses() {
        return courseRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public CourseDTO getCourseById(Long id) {
        Optional<Course> courseOpt = courseRepository.findById(id);
        return courseOpt.map(this::convertToDTO).orElse(null);
    }
    
    public CourseDTO getCourseByCode(String courseCode) {
        Optional<Course> courseOpt = courseRepository.findByCourseCode(courseCode);
        return courseOpt.map(this::convertToDTO).orElse(null);
    }
    
    public List<CourseDTO> getCoursesByDepartment(String department) {
        return courseRepository.findByDepartment(department).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public List<CourseDTO> getCoursesBySemester(String semester) {
        return courseRepository.findBySemester(semester).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public List<CourseDTO> searchCourses(String keyword) {
        return courseRepository.searchByKeyword(keyword).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public CourseDTO createCourse(CourseDTO courseDTO) {
        Optional<Course> existing = courseRepository.findByCourseCode(courseDTO.getCourseCode());
        if (existing.isPresent()) {
            throw new RuntimeException("课程代码已存在: " + courseDTO.getCourseCode());
        }
        
        Course course = convertToEntity(courseDTO);
        
        Integer predictedDifficulty = difficultyPredictionService.predictDifficulty(course);
        course.setDifficultyLevel(predictedDifficulty);
        course.setWorkloadFactor(difficultyPredictionService.calculateWorkloadFactor(predictedDifficulty));
        
        Course savedCourse = courseRepository.save(course);
        log.info("创建课程: {} - {}", savedCourse.getCourseCode(), savedCourse.getCourseName());
        
        return convertToDTO(savedCourse);
    }
    
    @Transactional
    public CourseDTO updateCourse(Long id, CourseDTO courseDTO) {
        Optional<Course> courseOpt = courseRepository.findById(id);
        if (!courseOpt.isPresent()) {
            throw new RuntimeException("课程不存在: " + id);
        }
        
        Course course = courseOpt.get();
        
        if (!course.getCourseCode().equals(courseDTO.getCourseCode())) {
            Optional<Course> existing = courseRepository.findByCourseCode(courseDTO.getCourseCode());
            if (existing.isPresent() && !existing.get().getId().equals(id)) {
                throw new RuntimeException("课程代码已存在: " + courseDTO.getCourseCode());
            }
        }
        
        BeanUtils.copyProperties(courseDTO, course, "id", "createTime");
        
        Integer predictedDifficulty = difficultyPredictionService.predictDifficulty(course);
        course.setDifficultyLevel(predictedDifficulty);
        course.setWorkloadFactor(difficultyPredictionService.calculateWorkloadFactor(predictedDifficulty));
        
        Course savedCourse = courseRepository.save(course);
        log.info("更新课程: {} - {}", savedCourse.getCourseCode(), savedCourse.getCourseName());
        
        return convertToDTO(savedCourse);
    }
    
    @Transactional
    public void deleteCourse(Long id) {
        Optional<Course> courseOpt = courseRepository.findById(id);
        if (!courseOpt.isPresent()) {
            throw new RuntimeException("课程不存在: " + id);
        }
        
        courseRepository.deleteById(id);
        log.info("删除课程: {}", id);
    }
    
    @Transactional
    public void updateAllCoursesDifficulty() {
        difficultyPredictionService.updateAllCoursesDifficulty();
    }
    
    public java.util.Map<String, Object> analyzeCourseDifficulty(Long courseId) {
        Optional<Course> courseOpt = courseRepository.findById(courseId);
        if (!courseOpt.isPresent()) {
            throw new RuntimeException("课程不存在: " + courseId);
        }
        
        return difficultyPredictionService.analyzeCourseDifficulty(courseOpt.get());
    }
    
    private CourseDTO convertToDTO(Course course) {
        CourseDTO dto = new CourseDTO();
        BeanUtils.copyProperties(course, dto);
        return dto;
    }
    
    private Course convertToEntity(CourseDTO dto) {
        Course course = new Course();
        BeanUtils.copyProperties(dto, course);
        return course;
    }
}
