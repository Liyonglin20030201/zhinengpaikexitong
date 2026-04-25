package com.zhihuikebiao.controller;

import com.zhihuikebiao.dto.CourseSelectionDTO;
import com.zhihuikebiao.service.CourseSelectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/selections")
@CrossOrigin(origins = "*")
public class CourseSelectionController {
    
    @Autowired
    private CourseSelectionService courseSelectionService;
    
    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<CourseSelectionDTO>> getSelectionsByStudent(@PathVariable Long studentId) {
        List<CourseSelectionDTO> selections = courseSelectionService.getSelectionsByStudent(studentId);
        return ResponseEntity.ok(selections);
    }
    
    @GetMapping("/student/{studentId}/semester/{semester}")
    public ResponseEntity<List<CourseSelectionDTO>> getSelectionsByStudentAndSemester(
            @PathVariable Long studentId, @PathVariable String semester) {
        List<CourseSelectionDTO> selections = courseSelectionService.getSelectionsByStudentAndSemester(studentId, semester);
        return ResponseEntity.ok(selections);
    }
    
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<CourseSelectionDTO>> getSelectionsByCourse(@PathVariable Long courseId) {
        List<CourseSelectionDTO> selections = courseSelectionService.getSelectionsByCourse(courseId);
        return ResponseEntity.ok(selections);
    }
    
    @PostMapping
    public ResponseEntity<CourseSelectionDTO> addSelection(
            @RequestParam Long studentId,
            @RequestParam Long courseId,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) Integer priorityLevel) {
        try {
            CourseSelectionDTO selection = courseSelectionService.addSelection(
                    studentId, courseId, 
                    semester != null ? semester : "2024-2025-1", 
                    priorityLevel);
            return ResponseEntity.ok(selection);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @DeleteMapping
    public ResponseEntity<Void> removeSelection(
            @RequestParam Long studentId,
            @RequestParam Long courseId) {
        try {
            courseSelectionService.removeSelection(studentId, courseId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @PutMapping("/status")
    public ResponseEntity<Void> updateSelectionStatus(
            @RequestParam Long studentId,
            @RequestParam Long courseId,
            @RequestParam String status) {
        try {
            courseSelectionService.updateSelectionStatus(studentId, courseId, status);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @PostMapping("/update-conflicts")
    public ResponseEntity<Void> updateAllConflictRiskScores(
            @RequestParam Long studentId,
            @RequestParam(required = false) String semester) {
        courseSelectionService.updateAllConflictRiskScores(
                studentId, semester != null ? semester : "2024-2025-1");
        return ResponseEntity.ok().build();
    }
}
