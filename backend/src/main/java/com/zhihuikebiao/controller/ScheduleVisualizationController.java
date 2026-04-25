package com.zhihuikebiao.controller;

import com.zhihuikebiao.dto.ScheduleItemDTO;
import com.zhihuikebiao.entity.Course;
import com.zhihuikebiao.entity.CourseSchedule;
import com.zhihuikebiao.entity.CourseSelection;
import com.zhihuikebiao.repository.CourseRepository;
import com.zhihuikebiao.repository.CourseScheduleRepository;
import com.zhihuikebiao.repository.CourseSelectionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/schedule")
@CrossOrigin(origins = "*")
public class ScheduleVisualizationController {
    
    @Autowired
    private CourseSelectionRepository courseSelectionRepository;
    
    @Autowired
    private CourseScheduleRepository courseScheduleRepository;
    
    @Autowired
    private CourseRepository courseRepository;
    
    private static final String[] COLOR_PALETTE = {
        "#5470c6", "#91cc75", "#fac858", "#ee6666", "#73c0de",
        "#3ba272", "#fc8452", "#9a60b4", "#ea7ccc", "#48b4bd"
    };
    
    @GetMapping("/student/{studentId}")
    public ResponseEntity<Map<String, Object>> getStudentSchedule(
            @PathVariable Long studentId,
            @RequestParam(required = false) String semester) {
        String actualSemester = semester != null ? semester : "2024-2025-1";
        
        List<CourseSelection> selections = courseSelectionRepository.findByStudentIdAndSemester(studentId, actualSemester);
        
        if (selections.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("scheduleItems", new ArrayList<>());
            result.put("timeAxis", buildTimeAxis());
            result.put("weekDays", buildWeekDays());
            result.put("message", "暂无选课记录");
            return ResponseEntity.ok(result);
        }
        
        List<Long> courseIds = selections.stream()
                .map(CourseSelection::getCourseId)
                .collect(Collectors.toList());
        
        Map<Long, Course> courseMap = courseRepository.findAllById(courseIds).stream()
                .collect(Collectors.toMap(Course::getId, c -> c));
        
        List<ScheduleItemDTO> scheduleItems = new ArrayList<>();
        Map<Long, String> courseColorMap = new HashMap<>();
        int colorIndex = 0;
        
        for (Long courseId : courseIds) {
            Course course = courseMap.get(courseId);
            if (course == null) continue;
            
            if (!courseColorMap.containsKey(courseId)) {
                courseColorMap.put(courseId, COLOR_PALETTE[colorIndex % COLOR_PALETTE.length]);
                colorIndex++;
            }
            
            List<CourseSchedule> schedules = courseScheduleRepository.findByCourseIdAndSemester(courseId, actualSemester);
            
            if (schedules.isEmpty()) {
                continue;
            }
            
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
                item.setColor(courseColorMap.get(courseId));
                item.setWeekType(schedule.getWeekType());
                
                scheduleItems.add(item);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("scheduleItems", scheduleItems);
        result.put("timeAxis", buildTimeAxis());
        result.put("weekDays", buildWeekDays());
        result.put("selectedCourses", courseMap.values().stream()
                .map(c -> {
                    Map<String, Object> courseInfo = new HashMap<>();
                    courseInfo.put("id", c.getId());
                    courseInfo.put("courseCode", c.getCourseCode());
                    courseInfo.put("courseName", c.getCourseName());
                    courseInfo.put("teacherName", c.getTeacherName());
                    courseInfo.put("credit", c.getCredit());
                    courseInfo.put("difficultyLevel", c.getDifficultyLevel());
                    courseInfo.put("color", courseColorMap.get(c.getId()));
                    return courseInfo;
                })
                .collect(Collectors.toList()));
        
        return ResponseEntity.ok(result);
    }
    
    @GetMapping("/demo")
    public ResponseEntity<Map<String, Object>> getDemoSchedule() {
        List<ScheduleItemDTO> demoItems = buildDemoScheduleItems();
        
        Map<String, Object> result = new HashMap<>();
        result.put("scheduleItems", demoItems);
        result.put("timeAxis", buildTimeAxis());
        result.put("weekDays", buildWeekDays());
        result.put("isDemo", true);
        
        return ResponseEntity.ok(result);
    }
    
    private List<Map<String, Object>> buildTimeAxis() {
        List<Map<String, Object>> timeAxis = new ArrayList<>();
        
        String[][] timeSlots = {
            {"第1节", "08:00-08:45"},
            {"第2节", "08:55-09:40"},
            {"第3节", "10:00-10:45"},
            {"第4节", "10:55-11:40"},
            {"第5节", "14:00-14:45"},
            {"第6节", "14:55-15:40"},
            {"第7节", "16:00-16:45"},
            {"第8节", "16:55-17:40"},
            {"第9节", "19:00-19:45"},
            {"第10节", "19:55-20:40"}
        };
        
        for (int i = 0; i < timeSlots.length; i++) {
            Map<String, Object> slot = new HashMap<>();
            slot.put("period", i + 1);
            slot.put("name", timeSlots[i][0]);
            slot.put("time", timeSlots[i][1]);
            timeAxis.add(slot);
        }
        
        return timeAxis;
    }
    
    private List<Map<String, Object>> buildWeekDays() {
        List<Map<String, Object>> weekDays = new ArrayList<>();
        
        String[] dayNames = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
        
        for (int i = 0; i < dayNames.length; i++) {
            Map<String, Object> day = new HashMap<>();
            day.put("dayOfWeek", i + 1);
            day.put("name", dayNames[i]);
            weekDays.add(day);
        }
        
        return weekDays;
    }
    
    private List<ScheduleItemDTO> buildDemoScheduleItems() {
        List<ScheduleItemDTO> items = new ArrayList<>();
        
        items.add(createDemoItem("CS101", "数据结构与算法", "张教授", "教学楼A-101", 1, 1, 2, 5, "#5470c6"));
        items.add(createDemoItem("CS101", "数据结构与算法", "张教授", "教学楼A-101", 3, 3, 4, 5, "#5470c6"));
        items.add(createDemoItem("CS201", "操作系统", "李教授", "教学楼B-201", 2, 1, 2, 4, "#91cc75"));
        items.add(createDemoItem("CS201", "操作系统", "李教授", "教学楼B-201", 4, 5, 6, 4, "#91cc75"));
        items.add(createDemoItem("CS301", "计算机网络", "王教授", "教学楼C-301", 1, 5, 6, 4, "#fac858"));
        items.add(createDemoItem("CS301", "计算机网络", "王教授", "教学楼C-301", 5, 1, 2, 4, "#fac858"));
        items.add(createDemoItem("MA101", "高等数学", "赵教授", "教学楼D-101", 2, 5, 6, 5, "#ee6666"));
        items.add(createDemoItem("MA101", "高等数学", "赵教授", "教学楼D-101", 4, 1, 2, 5, "#ee6666"));
        items.add(createDemoItem("EN101", "大学英语", "刘教授", "外语楼-201", 3, 1, 2, 2, "#73c0de"));
        items.add(createDemoItem("EN101", "大学英语", "刘教授", "外语楼-201", 5, 5, 6, 2, "#73c0de"));
        items.add(createDemoItem("CS401", "人工智能导论", "陈教授", "教学楼E-401", 3, 7, 8, 5, "#9a60b4"));
        items.add(createDemoItem("CS501", "软件工程", "周教授", "教学楼F-101", 5, 3, 4, 3, "#3ba272"));
        
        return items;
    }
    
    private ScheduleItemDTO createDemoItem(String code, String name, String teacher, 
                                            String classroom, int day, int start, int end, 
                                            int difficulty, String color) {
        ScheduleItemDTO item = new ScheduleItemDTO();
        item.setCourseCode(code);
        item.setCourseName(name);
        item.setTeacherName(teacher);
        item.setClassroom(classroom);
        item.setDayOfWeek(day);
        item.setStartPeriod(start);
        item.setEndPeriod(end);
        item.setDifficultyLevel(difficulty);
        item.setColor(color);
        item.setWeekType("ALL");
        return item;
    }
}
