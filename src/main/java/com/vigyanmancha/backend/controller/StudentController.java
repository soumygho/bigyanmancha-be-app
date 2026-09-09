package com.vigyanmancha.backend.controller;

import com.vigyanmancha.backend.annotation.AdminOrVigyankendraUser;
import com.vigyanmancha.backend.annotation.AdminUser;
import com.vigyanmancha.backend.dto.request.DRSheetRequest;
import com.vigyanmancha.backend.dto.request.StudentRequestDTO;
import com.vigyanmancha.backend.dto.response.DRSheetResponse;
import com.vigyanmancha.backend.dto.response.RollNumberAssignmentStatus;
import com.vigyanmancha.backend.dto.response.StudentResponseDto;
import com.vigyanmancha.backend.service.RollNumberAssignmentService;
import com.vigyanmancha.backend.service.StudentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/students")
@Tag(name = "Student enrollment api")
@CrossOrigin(origins = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE, RequestMethod.OPTIONS})
@RequiredArgsConstructor
public class StudentController {


    private final StudentService studentService;
    private final RollNumberAssignmentService rollNumberAssignmentService;

    @GetMapping(produces = "application/json")
    @AdminOrVigyankendraUser
    public List<StudentResponseDto> getAllStudents() {
        return studentService.getAll();
    }

    @GetMapping(path = "/vigyan-kendra/{id}", produces = "application/json")
    @AdminUser
    public List<StudentResponseDto> getAllStudentsByVigyanKendraId(@PathVariable Long id) {
        return studentService.getAllByVigyanKendraId(id);
    }

    @GetMapping(path = "/{id}", produces = "application/json")
    @AdminOrVigyankendraUser
    public StudentResponseDto getStudentById(@PathVariable Long id) {
        return studentService.getById(id);
    }

    @PostMapping(produces = "application/json", consumes = "application/json")
    @AdminOrVigyankendraUser
    public StudentResponseDto createStudent(@RequestBody StudentRequestDTO studentDTO) {
        return studentService.create(studentDTO);
    }

    @PutMapping(produces = "application/json", consumes = "application/json")
    @AdminOrVigyankendraUser
    public StudentResponseDto updateStudent(@RequestBody StudentRequestDTO studentDTO) {
        return studentService.update(studentDTO);
    }

    @DeleteMapping(path = "/{id}")
    @AdminOrVigyankendraUser
    public void deleteStudent(@PathVariable Long id) {
        studentService.delete(id);
    }

    @GetMapping(path = "/assign-roll-number/{vigyanKendraId}", produces = "application/json")
    @AdminUser
    public RollNumberAssignmentStatus assignRollNumber(@PathVariable("vigyanKendraId") Long vigyanKendraId) {
        return rollNumberAssignmentService.assignRollNumbers(vigyanKendraId);
    }

    //endpoint to get the roll number assignment status for a vigyan kendra
    @GetMapping(path = "/roll-number-assignment-status/{vigyanKendraId}", produces = "application/json")
    @AdminUser
    public RollNumberAssignmentStatus getRollNumberAssignmentStatus(@PathVariable("vigyanKendraId") Long vigyanKendraId) {
        return rollNumberAssignmentService.getRollNumberAssignmentStatus(vigyanKendraId);
    }

    @PostMapping(path = "/promote-students", produces = "application/json", consumes = "application/json")
    @AdminOrVigyankendraUser
    public List<StudentResponseDto> promoteStudentsToNextSession(@RequestBody Set<Long> studentIds) {
        return studentService.promoteStudents(studentIds);
    }

    @PostMapping(path = "/dr-sheet", produces = "application/json", consumes = "application/json")
    @AdminUser
    public List<DRSheetResponse> getDRSheetData(@RequestBody DRSheetRequest request) {
        return studentService.getDRSheetData(request.vigyanKendraId(), request.classId(), request.examCenterId());
    }
}

