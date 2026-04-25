package com.zhihuikebiao.service;

import com.zhihuikebiao.entity.Course;
import com.zhihuikebiao.entity.CourseConflict;
import com.zhihuikebiao.entity.CourseSchedule;
import com.zhihuikebiao.repository.CourseConflictRepository;
import com.zhihuikebiao.repository.CourseRepository;
import com.zhihuikebiao.repository.CourseScheduleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Slf4j
@Service
public class ConflictPredictionService {
    
    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private CourseScheduleRepository courseScheduleRepository;
    
    @Autowired
    private CourseConflictRepository courseConflictRepository;
    
    private static final BigDecimal TIME_CONFLICT_WEIGHT = new BigDecimal("0.4");
    private static final BigDecimal DIFFICULTY_CONFLICT_WEIGHT = new BigDecimal("0.35");
    private static final BigDecimal WORKLOAD_CONFLICT_WEIGHT = new BigDecimal("0.25");
    
    public BigDecimal predictConflictProbability(Course course1, Course course2) {
        BigDecimal timeConflictScore = calculateTimeConflictScore(course1, course2);
        BigDecimal difficultyConflictScore = calculateDifficultyConflictScore(course1, course2);
        BigDecimal workloadConflictScore = calculateWorkloadConflictScore(course1, course2);
        
        BigDecimal totalConflict = timeConflictScore.multiply(TIME_CONFLICT_WEIGHT)
                .add(difficultyConflictScore.multiply(DIFFICULTY_CONFLICT_WEIGHT))
                .add(workloadConflictScore.multiply(WORKLOAD_CONFLICT_WEIGHT));
        
        return totalConflict.setScale(2, RoundingMode.HALF_UP);
    }
    
    private BigDecimal calculateTimeConflictScore(Course course1, Course course2) {
        List<CourseSchedule> schedules1 = courseScheduleRepository.findByCourseId(course1.getId());
        List<CourseSchedule> schedules2 = courseScheduleRepository.findByCourseId(course2.getId());
        
        if (schedules1.isEmpty() || schedules2.isEmpty()) {
            return new BigDecimal("0.3");
        }
        
        BigDecimal maxConflict = BigDecimal.ZERO;
        
        for (CourseSchedule s1 : schedules1) {
            for (CourseSchedule s2 : schedules2) {
                if (s1.getDayOfWeek().equals(s2.getDayOfWeek())) {
                    boolean timeOverlap = !(s1.getEndPeriod() < s2.getStartPeriod() || 
                                           s2.getEndPeriod() < s1.getStartPeriod());
                    
                    if (timeOverlap) {
                        int overlapStart = Math.max(s1.getStartPeriod(), s2.getStartPeriod());
                        int overlapEnd = Math.min(s1.getEndPeriod(), s2.getEndPeriod());
                        int overlapPeriods = overlapEnd - overlapStart + 1;
                        
                        int maxPeriods = Math.max(s1.getEndPeriod() - s1.getStartPeriod() + 1,
                                                  s2.getEndPeriod() - s2.getStartPeriod() + 1);
                        
                        BigDecimal overlapRatio = new BigDecimal(overlapPeriods)
                                .divide(new BigDecimal(maxPeriods), 2, RoundingMode.HALF_UP);
                        
                        BigDecimal conflictScore = overlapRatio.multiply(new BigDecimal("0.7"))
                                .add(new BigDecimal("0.3"));
                        
                        if (conflictScore.compareTo(maxConflict) > 0) {
                            maxConflict = conflictScore;
                        }
                    }
                }
            }
        }
        
        return maxConflict.compareTo(BigDecimal.ZERO) > 0 ? maxConflict : new BigDecimal("0.2");
    }
    
    private BigDecimal calculateDifficultyConflictScore(Course course1, Course course2) {
        Integer d1 = course1.getDifficultyLevel() != null ? course1.getDifficultyLevel() : 3;
        Integer d2 = course2.getDifficultyLevel() != null ? course2.getDifficultyLevel() : 3;
        
        int difficultySum = d1 + d2;
        int difficultyProduct = d1 * d2;
        
        boolean bothHighDifficulty = d1 >= 4 && d2 >= 4;
        boolean oneHighOneLow = (d1 >= 4 && d2 <= 2) || (d2 >= 4 && d1 <= 2);
        
        BigDecimal baseScore = new BigDecimal(difficultyProduct).divide(new BigDecimal("25"), 2, RoundingMode.HALF_UP);
        
        if (bothHighDifficulty) {
            baseScore = baseScore.add(new BigDecimal("0.2"));
        }
        
        if (oneHighOneLow) {
            baseScore = baseScore.subtract(new BigDecimal("0.1"));
        }
        
        return baseScore.max(BigDecimal.ZERO).min(BigDecimal.ONE);
    }
    
    private BigDecimal calculateWorkloadConflictScore(Course course1, Course course2) {
        BigDecimal wf1 = course1.getWorkloadFactor() != null ? course1.getWorkloadFactor() : BigDecimal.ONE;
        BigDecimal wf2 = course2.getWorkloadFactor() != null ? course2.getWorkloadFactor() : BigDecimal.ONE;
        
        BigDecimal credit1 = course1.getCredit() != null ? course1.getCredit() : BigDecimal.ZERO;
        BigDecimal credit2 = course2.getCredit() != null ? course2.getCredit() : BigDecimal.ZERO;
        
        BigDecimal effectiveWorkload1 = credit1.multiply(wf1);
        BigDecimal effectiveWorkload2 = credit2.multiply(wf2);
        
        BigDecimal totalWorkload = effectiveWorkload1.add(effectiveWorkload2);
        
        BigDecimal maxAcceptable = new BigDecimal("8");
        BigDecimal minRisk = new BigDecimal("0.1");
        BigDecimal maxRisk = new BigDecimal("1.0");
        
        if (totalWorkload.compareTo(maxAcceptable) <= 0) {
            return minRisk;
        }
        
        BigDecimal excess = totalWorkload.subtract(maxAcceptable);
        BigDecimal riskIncrement = excess.divide(new BigDecimal("10"), 2, RoundingMode.HALF_UP)
                .multiply(maxRisk.subtract(minRisk));
        
        return minRisk.add(riskIncrement).min(maxRisk);
    }
    
    @Transactional
    public CourseConflict analyzeAndSaveConflict(Course course1, Course course2, String semester) {
        Optional<CourseConflict> existing = courseConflictRepository.findByCoursePairAndSemester(
                course1.getId(), course2.getId(), semester);
        
        if (existing.isPresent()) {
            return existing.get();
        }
        
        BigDecimal conflictProbability = predictConflictProbability(course1, course2);
        BigDecimal timeConflictScore = calculateTimeConflictScore(course1, course2);
        BigDecimal difficultyConflictScore = calculateDifficultyConflictScore(course1, course2);
        BigDecimal workloadConflictScore = calculateWorkloadConflictScore(course1, course2);
        
        CourseConflict conflict = new CourseConflict();
        conflict.setCourseId1(course1.getId());
        conflict.setCourseId2(course2.getId());
        conflict.setConflictProbability(conflictProbability);
        conflict.setTimeConflictScore(timeConflictScore);
        conflict.setDifficultyConflictScore(difficultyConflictScore);
        conflict.setWorkloadConflictScore(workloadConflictScore);
        conflict.setConflictType(determineConflictType(conflictProbability, timeConflictScore));
        conflict.setConflictDescription(generateConflictDescription(course1, course2, conflict));
        conflict.setSemester(semester);
        
        return courseConflictRepository.save(conflict);
    }
    
    private String determineConflictType(BigDecimal probability, BigDecimal timeConflict) {
        if (timeConflict.compareTo(new BigDecimal("0.6")) > 0) {
            return "时间冲突";
        } else if (probability.compareTo(new BigDecimal("0.7")) > 0) {
            return "高风险组合";
        } else if (probability.compareTo(new BigDecimal("0.5")) > 0) {
            return "中等风险组合";
        } else {
            return "低风险组合";
        }
    }
    
    private String generateConflictDescription(Course c1, Course c2, CourseConflict conflict) {
        StringBuilder desc = new StringBuilder();
        desc.append("课程【").append(c1.getCourseName()).append("】与【").append(c2.getCourseName()).append("】");
        
        if (conflict.getTimeConflictScore().compareTo(new BigDecimal("0.5")) > 0) {
            desc.append("存在时间重叠风险");
        }
        
        if (conflict.getDifficultyConflictScore().compareTo(new BigDecimal("0.6")) > 0) {
            desc.append("，两门课程难度都较高，学习压力大");
        }
        
        if (conflict.getWorkloadConflictScore().compareTo(new BigDecimal("0.5")) > 0) {
            desc.append("，合计学分与作业量较大");
        }
        
        if (desc.length() == ("课程【" + c1.getCourseName() + "】与【" + c2.getCourseName() + "】").length()) {
            desc.append("组合风险较低");
        }
        
        return desc.toString();
    }
    
    @Transactional
    public void analyzeAllConflicts(String semester) {
        List<Course> courses = courseRepository.findBySemester(semester);
        
        for (int i = 0; i < courses.size(); i++) {
            for (int j = i + 1; j < courses.size(); j++) {
                analyzeAndSaveConflict(courses.get(i), courses.get(j), semester);
            }
        }
        
        log.info("已完成学期 {} 所有课程冲突分析", semester);
    }
    
    public List<Map<String, Object>> analyzeCourseCombination(List<Course> courses) {
        List<Map<String, Object>> conflicts = new ArrayList<>();
        
        for (int i = 0; i < courses.size(); i++) {
            for (int j = i + 1; j < courses.size(); j++) {
                Course c1 = courses.get(i);
                Course c2 = courses.get(j);
                
                BigDecimal conflictProbability = predictConflictProbability(c1, c2);
                
                Map<String, Object> conflictInfo = new HashMap<>();
                conflictInfo.put("course1", c1);
                conflictInfo.put("course2", c2);
                conflictInfo.put("conflictProbability", conflictProbability);
                conflictInfo.put("timeConflictScore", calculateTimeConflictScore(c1, c2));
                conflictInfo.put("difficultyConflictScore", calculateDifficultyConflictScore(c1, c2));
                conflictInfo.put("workloadConflictScore", calculateWorkloadConflictScore(c1, c2));
                conflictInfo.put("suggestion", generateSuggestion(c1, c2, conflictProbability));
                
                conflicts.add(conflictInfo);
            }
        }
        
        conflicts.sort((a, b) -> ((BigDecimal) b.get("conflictProbability"))
                .compareTo((BigDecimal) a.get("conflictProbability")));
        
        return conflicts;
    }
    
    private String generateSuggestion(Course c1, Course c2, BigDecimal probability) {
        if (probability.compareTo(new BigDecimal("0.7")) > 0) {
            return "强烈建议避免同时选择这两门课程。如果必须选择，建议咨询导师并制定详细的学习计划。";
        } else if (probability.compareTo(new BigDecimal("0.5")) > 0) {
            return "这两门课程存在一定冲突风险。建议合理安排学习时间，可考虑将其中一门推迟到其他学期。";
        } else {
            return "这两门课程组合风险较低，可以同时选择。";
        }
    }
}
