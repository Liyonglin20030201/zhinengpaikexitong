package com.zhihuikebiao.service;

import com.zhihuikebiao.dto.StudentDTO;
import com.zhihuikebiao.entity.Student;
import com.zhihuikebiao.repository.StudentRepository;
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
public class StudentService {
    
    @Autowired
    private StudentRepository studentRepository;
    
    public List<StudentDTO> getAllStudents() {
        return studentRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public StudentDTO getStudentById(Long id) {
        Optional<Student> studentOpt = studentRepository.findById(id);
        return studentOpt.map(this::convertToDTO).orElse(null);
    }
    
    public StudentDTO getStudentByStudentId(String studentId) {
        Optional<Student> studentOpt = studentRepository.findByStudentId(studentId);
        return studentOpt.map(this::convertToDTO).orElse(null);
    }
    
    public List<StudentDTO> getStudentsByDepartment(String department) {
        return studentRepository.findByDepartment(department).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public List<StudentDTO> getStudentsByGrade(String grade) {
        return studentRepository.findByGrade(grade).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    public List<StudentDTO> searchStudents(String keyword) {
        return studentRepository.searchByKeyword(keyword).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public StudentDTO createStudent(StudentDTO studentDTO) {
        Optional<Student> existing = studentRepository.findByStudentId(studentDTO.getStudentId());
        if (existing.isPresent()) {
            throw new RuntimeException("学号已存在: " + studentDTO.getStudentId());
        }
        
        Student student = convertToEntity(studentDTO);
        Student savedStudent = studentRepository.save(student);
        log.info("创建学生: {} - {}", savedStudent.getStudentId(), savedStudent.getStudentName());
        
        return convertToDTO(savedStudent);
    }
    
    @Transactional
    public StudentDTO updateStudent(Long id, StudentDTO studentDTO) {
        Optional<Student> studentOpt = studentRepository.findById(id);
        if (!studentOpt.isPresent()) {
            throw new RuntimeException("学生不存在: " + id);
        }
        
        Student student = studentOpt.get();
        
        if (!student.getStudentId().equals(studentDTO.getStudentId())) {
            Optional<Student> existing = studentRepository.findByStudentId(studentDTO.getStudentId());
            if (existing.isPresent() && !existing.get().getId().equals(id)) {
                throw new RuntimeException("学号已存在: " + studentDTO.getStudentId());
            }
        }
        
        BeanUtils.copyProperties(studentDTO, student, "id", "createTime");
        Student savedStudent = studentRepository.save(student);
        log.info("更新学生: {} - {}", savedStudent.getStudentId(), savedStudent.getStudentName());
        
        return convertToDTO(savedStudent);
    }
    
    @Transactional
    public void deleteStudent(Long id) {
        Optional<Student> studentOpt = studentRepository.findById(id);
        if (!studentOpt.isPresent()) {
            throw new RuntimeException("学生不存在: " + id);
        }
        
        studentRepository.deleteById(id);
        log.info("删除学生: {}", id);
    }
    
    private StudentDTO convertToDTO(Student student) {
        StudentDTO dto = new StudentDTO();
        BeanUtils.copyProperties(student, dto);
        return dto;
    }
    
    private Student convertToEntity(StudentDTO dto) {
        Student student = new Student();
        BeanUtils.copyProperties(dto, student);
        return student;
    }
}
