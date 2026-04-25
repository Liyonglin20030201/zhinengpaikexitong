package com.zhihuikebiao.service;

import com.zhihuikebiao.entity.Course;
import com.zhihuikebiao.repository.CourseRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class CourseDifficultyPredictionService {
    
    @Autowired
    private CourseRepository courseRepository;
    
    private static final Map<String, Integer> COURSE_TYPE_DIFFICULTY_BASE = new HashMap<>();
    private static final Map<Integer, BigDecimal> DIFFICULTY_WORKLOAD_FACTOR = new HashMap<>();
    
    static {
        COURSE_TYPE_DIFFICULTY_BASE.put("必修", 4);
        COURSE_TYPE_DIFFICULTY_BASE.put("专业核心", 5);
        COURSE_TYPE_DIFFICULTY_BASE.put("专业选修", 3);
        COURSE_TYPE_DIFFICULTY_BASE.put("公共必修", 3);
        COURSE_TYPE_DIFFICULTY_BASE.put("公共选修", 2);
        COURSE_TYPE_DIFFICULTY_BASE.put("实验", 2);
        COURSE_TYPE_DIFFICULTY_BASE.put("实践", 2);
        
        DIFFICULTY_WORKLOAD_FACTOR.put(1, new BigDecimal("0.5"));
        DIFFICULTY_WORKLOAD_FACTOR.put(2, new BigDecimal("0.7"));
        DIFFICULTY_WORKLOAD_FACTOR.put(3, new BigDecimal("1.0"));
        DIFFICULTY_WORKLOAD_FACTOR.put(4, new BigDecimal("1.3"));
        DIFFICULTY_WORKLOAD_FACTOR.put(5, new BigDecimal("1.6"));
    }
    
    public Integer predictDifficulty(Course course) {
        int baseDifficulty = COURSE_TYPE_DIFFICULTY_BASE.getOrDefault(course.getCourseType(), 3);
        
        int creditFactor = course.getCredit().intValue();
        int hoursFactor = course.getTotalHours() / 32;
        
        int difficulty = baseDifficulty + creditFactor / 2 + hoursFactor / 2;
        
        if (course.getIsCoreCourse() != null && course.getIsCoreCourse()) {
            difficulty += 1;
        }
        
        if (course.getPrerequisiteCourses() != null && !course.getPrerequisiteCourses().isEmpty()) {
            int prerequisiteCount = course.getPrerequisiteCourses().split(",").length;
            difficulty += Math.min(prerequisiteCount, 2);
        }
        
        difficulty = Math.max(1, Math.min(5, difficulty));
        
        log.info("课程 {} 难度预测结果: {} (基础: {}, 学分因子: {}, 课时因子: {})",
                course.getCourseName(), difficulty, baseDifficulty, creditFactor / 2, hoursFactor / 2);
        
        return difficulty;
    }
    
    public BigDecimal calculateWorkloadFactor(Integer difficultyLevel) {
        return DIFFICULTY_WORKLOAD_FACTOR.getOrDefault(difficultyLevel, BigDecimal.ONE);
    }
    
    public Map<String, Object> analyzeCourseDifficulty(Course course) {
        Map<String, Object> analysis = new HashMap<>();
        
        Integer predictedDifficulty = predictDifficulty(course);
        BigDecimal workloadFactor = calculateWorkloadFactor(predictedDifficulty);
        
        analysis.put("courseId", course.getId());
        analysis.put("courseCode", course.getCourseCode());
        analysis.put("courseName", course.getCourseName());
        analysis.put("predictedDifficulty", predictedDifficulty);
        analysis.put("workloadFactor", workloadFactor);
        analysis.put("difficultyDescription", getDifficultyDescription(predictedDifficulty));
        
        Map<String, Object> factors = new HashMap<>();
        factors.put("courseType", course.getCourseType());
        factors.put("courseTypeBaseDifficulty", COURSE_TYPE_DIFFICULTY_BASE.getOrDefault(course.getCourseType(), 3));
        factors.put("credit", course.getCredit());
        factors.put("totalHours", course.getTotalHours());
        factors.put("isCoreCourse", course.getIsCoreCourse());
        factors.put("hasPrerequisites", course.getPrerequisiteCourses() != null && !course.getPrerequisiteCourses().isEmpty());
        
        analysis.put("influencingFactors", factors);
        
        return analysis;
    }
    
    private String getDifficultyDescription(Integer difficulty) {
        switch (difficulty) {
            case 1: return "简单 - 学习压力小，适合所有学生";
            case 2: return "较易 - 学习压力较小，适合大多数学生";
            case 3: return "中等 - 需要一定的学习投入";
            case 4: return "较难 - 学习压力较大，需要较多时间投入";
            case 5: return "困难 - 学习压力很大，作业量大，建议与其他高难度课程错开";
            default: return "未知";
        }
    }
    
    public void updateAllCoursesDifficulty() {
        List<Course> courses = courseRepository.findAll();
        for (Course course : courses) {
            Integer predictedDifficulty = predictDifficulty(course);
            BigDecimal workloadFactor = calculateWorkloadFactor(predictedDifficulty);
            
            course.setDifficultyLevel(predictedDifficulty);
            course.setWorkloadFactor(workloadFactor);
            course.setDifficultyDescription(getDifficultyDescription(predictedDifficulty));
            
            courseRepository.save(course);
        }
        log.info("已完成所有课程难度预测更新");
    }
}
