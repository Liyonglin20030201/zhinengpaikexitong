package com.zhihuikebiao.service;

import com.zhihuikebiao.dto.*;
import com.zhihuikebiao.entity.*;
import com.zhihuikebiao.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ScheduleRecommendationService {
    
    @Autowired
    private StudentRepository studentRepository;
    
    @Autowired
    private CourseRepository courseRepository;
    
    @Autowired
    private CourseSelectionRepository courseSelectionRepository;
    
    @Autowired
    private CourseScheduleRepository courseScheduleRepository;
    
    @Autowired
    private ScheduleRecommendationRepository scheduleRecommendationRepository;
    
    @Autowired
    private ConflictPredictionService conflictPredictionService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    private static final BigDecimal MIN_CREDITS = new BigDecimal("12");
    private static final BigDecimal MAX_CREDITS = new BigDecimal("20");
    private static final BigDecimal OPTIMAL_CREDITS = new BigDecimal("15");
    private static final int MAX_HIGH_DIFFICULTY_COURSES = 2;
    private static final String[] COLOR_PALETTE = {
        "#5470c6", "#91cc75", "#fac858", "#ee6666", "#73c0de",
        "#3ba272", "#fc8452", "#9a60b4", "#ea7ccc", "#48b4bd"
    };
    
    public List<RecommendationResultDTO> generateRecommendations(Long studentId, String semester) {
        Optional<Student> studentOpt = studentRepository.findById(studentId);
        if (!studentOpt.isPresent()) {
            throw new RuntimeException("学生不存在");
        }
        
        Student student = studentOpt.get();
        
        List<CourseSelection> intentionCourses = courseSelectionRepository
                .findByStudentIdAndStatus(studentId, "INTENTION");
        
        if (intentionCourses.isEmpty()) {
            throw new RuntimeException("学生没有选择意向课程");
        }
        
        List<Course> courses = intentionCourses.stream()
                .map(cs -> courseRepository.findById(cs.getCourseId()).orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        
        List<List<Course>> combinations = generateCourseCombinations(courses);
        
        List<RecommendationResultDTO> recommendations = new ArrayList<>();
        
        for (List<Course> combination : combinations) {
            RecommendationResultDTO result = evaluateCombination(student, combination, semester);
            if (result != null) {
                recommendations.add(result);
            }
        }
        
        recommendations.sort((a, b) -> b.getRecommendationScore().compareTo(a.getRecommendationScore()));
        
        return recommendations.stream()
                .limit(5)
                .collect(Collectors.toList());
    }
    
    private List<List<Course>> generateCourseCombinations(List<Course> courses) {
        List<List<Course>> combinations = new ArrayList<>();
        int n = courses.size();
        
        for (int mask = 1; mask < (1 << n); mask++) {
            List<Course> combination = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                if ((mask & (1 << i)) != 0) {
                    combination.add(courses.get(i));
                }
            }
            
            BigDecimal totalCredits = combination.stream()
                    .map(Course::getCredit)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            if (totalCredits.compareTo(MIN_CREDITS) >= 0 && totalCredits.compareTo(MAX_CREDITS) <= 0) {
                combinations.add(combination);
            }
        }
        
        return combinations;
    }
    
    private RecommendationResultDTO evaluateCombination(Student student, List<Course> combination, String semester) {
        BigDecimal totalCredits = combination.stream()
                .map(Course::getCredit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        long highDifficultyCount = combination.stream()
                .filter(c -> c.getDifficultyLevel() != null && c.getDifficultyLevel() >= 4)
                .count();
        
        if (highDifficultyCount > MAX_HIGH_DIFFICULTY_COURSES) {
            return null;
        }
        
        List<Map<String, Object>> conflictAnalysis = conflictPredictionService.analyzeCourseCombination(combination);
        
        BigDecimal totalConflictScore = conflictAnalysis.stream()
                .map(ca -> (BigDecimal) ca.get("conflictProbability"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal averageDifficulty = combination.stream()
                .map(c -> BigDecimal.valueOf(c.getDifficultyLevel() != null ? c.getDifficultyLevel() : 3))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(combination.size()), 2, RoundingMode.HALF_UP);
        
        BigDecimal workloadBalanceScore = calculateWorkloadBalance(combination);
        
        BigDecimal recommendationScore = calculateRecommendationScore(
                totalCredits, totalConflictScore, averageDifficulty, workloadBalanceScore);
        
        List<ScheduleItemDTO> scheduleItems = buildScheduleItems(combination, semester);
        
        List<ConflictAnalysisDTO> conflictDTOs = buildConflictAnalysisDTOs(conflictAnalysis);
        
        RecommendationResultDTO result = new RecommendationResultDTO();
        result.setRecommendationName("推荐方案 - " + totalCredits + "学分");
        result.setSelectedCourses(combination.stream().map(this::convertToDTO).collect(Collectors.toList()));
        result.setScheduleItems(scheduleItems);
        result.setTotalCredits(totalCredits);
        result.setTotalConflictScore(totalConflictScore);
        result.setAverageDifficulty(averageDifficulty);
        result.setWorkloadBalanceScore(workloadBalanceScore);
        result.setRecommendationScore(recommendationScore);
        result.setSemester(semester);
        result.setPotentialConflicts(conflictDTOs);
        result.setImprovementSuggestion(generateImprovementSuggestion(combination, conflictAnalysis));
        
        return result;
    }
    
    private BigDecimal calculateWorkloadBalance(List<Course> combination) {
        Map<Integer, BigDecimal> dailyWorkload = new HashMap<>();
        for (int i = 1; i <= 7; i++) {
            dailyWorkload.put(i, BigDecimal.ZERO);
        }
        
        for (Course course : combination) {
            List<CourseSchedule> schedules = courseScheduleRepository.findByCourseId(course.getId());
            BigDecimal courseWorkload = course.getCredit()
                    .multiply(course.getWorkloadFactor() != null ? course.getWorkloadFactor() : BigDecimal.ONE);
            
            for (CourseSchedule schedule : schedules) {
                int periods = schedule.getEndPeriod() - schedule.getStartPeriod() + 1;
                BigDecimal periodWorkload = courseWorkload
                        .multiply(BigDecimal.valueOf(periods))
                        .divide(BigDecimal.valueOf(schedules.size() * 2), 2, RoundingMode.HALF_UP);
                
                dailyWorkload.merge(schedule.getDayOfWeek(), periodWorkload, BigDecimal::add);
            }
        }
        
        List<BigDecimal> workloads = new ArrayList<>(dailyWorkload.values());
        if (workloads.isEmpty()) {
            return BigDecimal.ONE;
        }
        
        BigDecimal avg = workloads.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(workloads.size()), 2, RoundingMode.HALF_UP);
        
        if (avg.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ONE;
        }
        
        BigDecimal variance = workloads.stream()
                .map(w -> w.subtract(avg).pow(2))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(workloads.size()), 2, RoundingMode.HALF_UP);
        
        BigDecimal stdDev = BigDecimal.valueOf(Math.sqrt(variance.doubleValue()));
        
        BigDecimal balanceScore = BigDecimal.ONE
                .subtract(stdDev.divide(avg.add(BigDecimal.ONE), 2, RoundingMode.HALF_UP));
        
        return balanceScore.max(BigDecimal.ZERO);
    }
    
    private BigDecimal calculateRecommendationScore(BigDecimal totalCredits, 
                                                     BigDecimal totalConflictScore,
                                                     BigDecimal averageDifficulty,
                                                     BigDecimal workloadBalanceScore) {
        BigDecimal creditScore;
        if (totalCredits.compareTo(OPTIMAL_CREDITS) <= 0) {
            creditScore = totalCredits.divide(OPTIMAL_CREDITS, 2, RoundingMode.HALF_UP);
        } else {
            creditScore = BigDecimal.ONE
                    .subtract(totalCredits.subtract(OPTIMAL_CREDITS)
                            .divide(MAX_CREDITS.subtract(OPTIMAL_CREDITS).add(BigDecimal.ONE), 2, RoundingMode.HALF_UP));
        }
        creditScore = creditScore.max(BigDecimal.ZERO);
        
        BigDecimal conflictScore = BigDecimal.ONE
                .subtract(totalConflictScore.divide(new BigDecimal("10"), 2, RoundingMode.HALF_UP));
        conflictScore = conflictScore.max(BigDecimal.ZERO);
        
        BigDecimal difficultyScore;
        if (averageDifficulty.compareTo(new BigDecimal("3")) <= 0) {
            difficultyScore = BigDecimal.ONE;
        } else {
            difficultyScore = BigDecimal.ONE
                    .subtract(averageDifficulty.subtract(new BigDecimal("3"))
                            .divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP)
                            .multiply(new BigDecimal("0.3")));
        }
        
        BigDecimal finalScore = creditScore.multiply(new BigDecimal("0.3"))
                .add(conflictScore.multiply(new BigDecimal("0.35")))
                .add(difficultyScore.multiply(new BigDecimal("0.15")))
                .add(workloadBalanceScore.multiply(new BigDecimal("0.2")));
        
        return finalScore.setScale(2, RoundingMode.HALF_UP);
    }
    
    private List<ScheduleItemDTO> buildScheduleItems(List<Course> courses, String semester) {
        List<ScheduleItemDTO> items = new ArrayList<>();
        Map<Long, String> courseColorMap = new HashMap<>();
        int colorIndex = 0;
        
        for (Course course : courses) {
            if (!courseColorMap.containsKey(course.getId())) {
                courseColorMap.put(course.getId(), COLOR_PALETTE[colorIndex % COLOR_PALETTE.length]);
                colorIndex++;
            }
            
            List<CourseSchedule> schedules = courseScheduleRepository.findByCourseIdAndSemester(course.getId(), semester);
            
            for (CourseSchedule schedule : schedules) {
                ScheduleItemDTO item = new ScheduleItemDTO();
                item.setCourseId(course.getId());
                item.setCourseCode(course.getCourseCode());
                item.setCourseName(course.getCourseName());
                item.setTeacherName(course.getTeacherName());
                item.setClassroom(schedule.getClassroom());
                item.setDayOfWeek(schedule.getDayOfWeek());
                item.setStartPeriod(schedule.getStartPeriod());
                item.setEndPeriod(schedule.getEndPeriod());
                item.setDifficultyLevel(course.getDifficultyLevel());
                item.setWorkloadFactor(course.getWorkloadFactor());
                item.setColor(courseColorMap.get(course.getId()));
                item.setWeekType(schedule.getWeekType());
                
                items.add(item);
            }
        }
        
        return items;
    }
    
    private List<ConflictAnalysisDTO> buildConflictAnalysisDTOs(List<Map<String, Object>> conflictAnalysis) {
        return conflictAnalysis.stream()
                .map(ca -> {
                    ConflictAnalysisDTO dto = new ConflictAnalysisDTO();
                    Course c1 = (Course) ca.get("course1");
                    Course c2 = (Course) ca.get("course2");
                    
                    dto.setCourseId1(c1.getId());
                    dto.setCourseCode1(c1.getCourseCode());
                    dto.setCourseName1(c1.getCourseName());
                    dto.setCourseId2(c2.getId());
                    dto.setCourseCode2(c2.getCourseCode());
                    dto.setCourseName2(c2.getCourseName());
                    dto.setConflictProbability((BigDecimal) ca.get("conflictProbability"));
                    dto.setTimeConflictScore((BigDecimal) ca.get("timeConflictScore"));
                    dto.setDifficultyConflictScore((BigDecimal) ca.get("difficultyConflictScore"));
                    dto.setWorkloadConflictScore((BigDecimal) ca.get("workloadConflictScore"));
                    dto.setSuggestion((String) ca.get("suggestion"));
                    
                    return dto;
                })
                .collect(Collectors.toList());
    }
    
    private String generateImprovementSuggestion(List<Course> combination, 
                                                   List<Map<String, Object>> conflictAnalysis) {
        StringBuilder suggestion = new StringBuilder();
        
        List<Map<String, Object>> highRiskConflicts = conflictAnalysis.stream()
                .filter(ca -> ((BigDecimal) ca.get("conflictProbability")).compareTo(new BigDecimal("0.5")) > 0)
                .collect(Collectors.toList());
        
        if (!highRiskConflicts.isEmpty()) {
            suggestion.append("存在").append(highRiskConflicts.size()).append("组高风险课程组合。");
            
            Map<String, Object> highestRisk = highRiskConflicts.get(0);
            Course c1 = (Course) highestRisk.get("course1");
            Course c2 = (Course) highestRisk.get("course2");
            suggestion.append("建议优先考虑调整【").append(c1.getCourseName())
                    .append("】或【").append(c2.getCourseName()).append("】。");
        }
        
        long highDifficultyCount = combination.stream()
                .filter(c -> c.getDifficultyLevel() != null && c.getDifficultyLevel() >= 4)
                .count();
        
        if (highDifficultyCount > MAX_HIGH_DIFFICULTY_COURSES) {
            suggestion.append("当前选择了").append(highDifficultyCount)
                    .append("门高难度课程（建议不超过").append(MAX_HIGH_DIFFICULTY_COURSES).append("门），")
                    .append("建议将部分高难度课程推迟到其他学期。");
        }
        
        if (suggestion.length() == 0) {
            suggestion.append("当前课程组合较为合理，可以按此方案选课。");
        }
        
        return suggestion.toString();
    }
    
    @Transactional
    public ScheduleRecommendation saveRecommendation(Long studentId, RecommendationResultDTO resultDTO) {
        ScheduleRecommendation recommendation = new ScheduleRecommendation();
        recommendation.setStudentId(studentId);
        recommendation.setRecommendationName(resultDTO.getRecommendationName());
        recommendation.setTotalCredits(resultDTO.getTotalCredits());
        recommendation.setTotalConflictScore(resultDTO.getTotalConflictScore());
        recommendation.setAverageDifficulty(resultDTO.getAverageDifficulty());
        recommendation.setWorkloadBalanceScore(resultDTO.getWorkloadBalanceScore());
        recommendation.setRecommendationScore(resultDTO.getRecommendationScore());
        recommendation.setSemester(resultDTO.getSemester());
        recommendation.setIsApproved(false);
        
        try {
            List<String> courseIds = resultDTO.getSelectedCourses().stream()
                    .map(c -> String.valueOf(c.getId()))
                    .collect(Collectors.toList());
            recommendation.setSelectedCourses(String.join(",", courseIds));
            
            recommendation.setScheduleData(objectMapper.writeValueAsString(resultDTO.getScheduleItems()));
        } catch (JsonProcessingException e) {
            log.error("序列化排课数据失败", e);
        }
        
        return scheduleRecommendationRepository.save(recommendation);
    }
    
    private CourseDTO convertToDTO(Course course) {
        CourseDTO dto = new CourseDTO();
        BeanUtils.copyProperties(course, dto);
        return dto;
    }
}
