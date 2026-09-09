package com.vigyanmancha.backend.service;

import com.vigyanmancha.backend.domain.postgres.EnrollmentSession;
import com.vigyanmancha.backend.domain.postgres.ExaminationCentreDetails;
import com.vigyanmancha.backend.domain.postgres.Student;
import com.vigyanmancha.backend.domain.postgres.StudentClass;
import com.vigyanmancha.backend.dto.response.RollNumberAssignmentStatus;
import com.vigyanmancha.backend.repository.postgres.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RollNumberAssignmentService {
    private final VigyanKendraRepository vigyanKendraRepository;
    private final ExaminationCentreDetailsRepository examinationCentreRepository;
    private final StudentRepository studentRepository;
    private final StudentClassRepository studentClassRepository;
    private final EnrollmentSessionService enrollmentSessionService;
    private final ExaminationCentreDetailsService examinationCentreDetailsService;
    private final ConcurrentHashMap<String, String> rollNumberMap = new ConcurrentHashMap<>();
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final StudentBatchPersistenceService studentBatchPersistenceService;

    public RollNumberAssignmentStatus assignRollNumbers(Long vigyanKendraId) {
        String lock = rollNumberMap.putIfAbsent(vigyanKendraId.toString(), "LOCKED");
        var vigyanKendraDetails = vigyanKendraRepository.getById(vigyanKendraId);
        var resp = new RollNumberAssignmentStatus();
        if (Objects.nonNull(lock)) {
            resp.setMessage("Roll number assignment is already in progress for the specified Vigyan Kendra " + vigyanKendraDetails.getName() + ".");
            return resp;
        }
        try {
            executorService.submit(() -> {
                try {
                    assignRollNumbersInternal(vigyanKendraId);
                } catch (Exception e) {
                    log.error("Error while assigning roll numbers for Vigyan Kendra ID: " + vigyanKendraId, e);
                } finally {
                    rollNumberMap.remove(vigyanKendraId.toString());
                }
            });
        } catch (Exception e) {
            rollNumberMap.remove(vigyanKendraId.toString());
            throw e;
        }
        resp.setMessage("Roll number assignment started for the specified Vigyan Kendra " + vigyanKendraDetails.getName() + ".");
        return resp;
    }

    public RollNumberAssignmentStatus getRollNumberAssignmentStatus(Long vigyanKendraId) {
        var vigyanKendraDetails = vigyanKendraRepository.getById(vigyanKendraId);
        RollNumberAssignmentStatus resp = new RollNumberAssignmentStatus();
        if (rollNumberMap.containsKey(vigyanKendraId.toString())) {
            resp.setMessage("Roll number assignment is in progress for the specified Vigyan Kendra " + vigyanKendraDetails.getName() + ".");
        } else {
            resp.setMessage("No roll number assignment is in progress for the specified Vigyan Kendra " + vigyanKendraDetails.getName() + ".");
        }
        return resp;
    }

    private void assignRollNumbersInternal(Long vigyanKendraId) {
        EnrollmentSession enrollmentSession = enrollmentSessionService.validateAndGetEnrollmentSessionForCreate();
        //get all classes and assign roll number to all students in that class
        List<StudentClass> studentClassList = studentClassRepository.findAll();
        //get all exam centers and assign roll number to all students in that exam center and sort by name
        List<ExaminationCentreDetails> examinationCentreDetailsList = examinationCentreDetailsService.getExaminationCentresByVigyanKendra(vigyanKendraId).stream().sorted(Comparator.comparing(ExaminationCentreDetails::getName)).collect(Collectors.toList());
        //now find students by vigyan kendra and enrollment session and exam center and class and assign roll number to them
        for (StudentClass studentClass : studentClassList) {
            AtomicInteger number = new AtomicInteger();
            for (ExaminationCentreDetails examinationCentreDetails : examinationCentreDetailsList) {
                List<Student> studentList = studentRepository.findByVigyanKendraAndEnrollmentSessionAndExamCenterAndClass(vigyanKendraId, enrollmentSession, examinationCentreDetails, studentClass);
                //sort by school name and then by student name and then assign roll number to them
                studentList = studentList.stream()
                        .sorted(Comparator.comparing((Student s) -> s.getSchoolDetails().getName()).thenComparing(Student::getName))
                        .map(student -> {
                            student.setNumber(String.format("%04d", number.incrementAndGet()));
                            return student;
                        }).collect(Collectors.toUnmodifiableList());
                log.info("Assigning roll numbers for Vigyan Kendra ID: {}, Exam Center: {}, Class: {}, Total Students: {}", vigyanKendraId, examinationCentreDetails.getName(), studentClass.getName(), studentList.size());
                //chunk and save in batches of 25
                int batchSize = 25;
                for (int i = 0; i < studentList.size(); i += batchSize) {
                    int end = Math.min(i + batchSize, studentList.size());
                    List<Student> batchList = studentList.subList(i, end);
                    studentBatchPersistenceService.saveStudentsInBatches(batchList);
                }
            }
        }
    }
}
