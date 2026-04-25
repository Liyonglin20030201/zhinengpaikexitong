package com.zhihuikebiao.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class RecommendationResultDTO {
    private Long recommendationId;
    private String recommendationName;
    private List<CourseDTO> selectedCourses;
    private List<ScheduleItemDTO> scheduleItems;
    private BigDecimal totalCredits;
    private BigDecimal totalConflictScore;
    private BigDecimal averageDifficulty;
    private BigDecimal workloadBalanceScore;
    private BigDecimal recommendationScore;
    private String semester;
    private List<ConflictAnalysisDTO> potentialConflicts;
    private String improvementSuggestion;
}
