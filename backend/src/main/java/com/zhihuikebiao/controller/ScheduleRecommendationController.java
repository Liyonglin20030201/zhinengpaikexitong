package com.zhihuikebiao.controller;

import com.zhihuikebiao.dto.RecommendationResultDTO;
import com.zhihuikebiao.service.ScheduleRecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@CrossOrigin(origins = "*")
public class ScheduleRecommendationController {
    
    @Autowired
    private ScheduleRecommendationService scheduleRecommendationService;
    
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<RecommendationResultDTO>> generateRecommendations(
            @PathVariable Long studentId,
            @RequestParam(required = false) String semester) {
        try {
            List<RecommendationResultDTO> recommendations = scheduleRecommendationService.generateRecommendations(
                    studentId, semester != null ? semester : "2024-2025-1");
            return ResponseEntity.ok(recommendations);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @PostMapping("/save")
    public ResponseEntity<Void> saveRecommendation(
            @RequestParam Long studentId,
            @RequestBody RecommendationResultDTO resultDTO) {
        try {
            scheduleRecommendationService.saveRecommendation(studentId, resultDTO);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
