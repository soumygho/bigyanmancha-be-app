package com.vigyanmancha.backend.service;

import com.vigyanmancha.backend.domain.postgres.EnrollmentSession;
import com.vigyanmancha.backend.dto.response.RollNumberAssignmentStatus;
import com.vigyanmancha.backend.repository.postgres.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
    private final ConcurrentHashMap<String, Long> rollNumberMap = new ConcurrentHashMap<>();
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final StudentBatchPersistenceService studentBatchPersistenceService;

    public RollNumberAssignmentStatus assignRollNumbers(Long vigyanKendraId) {
        Long lock = rollNumberMap.putIfAbsent(vigyanKendraId.toString(), 0L);
        var name = vigyanKendraRepository.findNameById(vigyanKendraId);
        var resp = new RollNumberAssignmentStatus();
        if (Objects.nonNull(lock)) {
            resp.setMessage("Roll number assignment is already in progress for the specified Vigyan Kendra " + name + ".");
            return resp;
        }
        try {
            executorService.submit(() -> {
                try {
                    assignRollNumbersInternal(vigyanKendraId, name);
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
        resp.setMessage("Roll number assignment started for the specified Vigyan Kendra " + name + ".");
        return resp;
    }

    public RollNumberAssignmentStatus getRollNumberAssignmentStatus(Long vigyanKendraId) {
        var name = vigyanKendraRepository.findNameById(vigyanKendraId);
        RollNumberAssignmentStatus resp = new RollNumberAssignmentStatus();
        if (rollNumberMap.containsKey(vigyanKendraId.toString())) {
            resp.setMessage("Roll number assignment is in progress for the specified Vigyan Kendra " + name + ", processed " + rollNumberMap.get(vigyanKendraId.toString()) + " students.");
        } else {
            resp.setMessage("No roll number assignment is in progress for the specified Vigyan Kendra " + name + ".");
        }
        return resp;
    }

    private void assignRollNumbersInternal(Long vigyanKendraId, String vigyanKendraName) {
        EnrollmentSession enrollmentSession = enrollmentSessionService.validateAndGetEnrollmentSessionForCreate();
        //get all classes and assign roll number to all students in that class
        List<Long> studentClassIds = studentClassRepository.findAllIds();
        //get all exam centers and assign roll number to all students in that exam center and sort by name
        List<Long> examCenterIds = examinationCentreRepository.findIdsByVigyanKendraId(vigyanKendraId);
        //now find students by vigyan kendra and enrollment session and exam center and class and assign roll number to them
        long count = 0;
        for (Long studentClassId : studentClassIds) {
            int rollNumber = 1;
            for (Long examCenterId : examCenterIds) {
                List<RollUpdateContext> rollUpdateContexts = new ArrayList<>();
                List<Long> studentIds = studentRepository.findIdsByVigyanKendraIdAndEnrollmentSessionIDAndExamCenterIDAndClassId(vigyanKendraId, enrollmentSession.getId(), examCenterId, studentClassId);
                log.info("Assigning roll numbers for Vigyan Kendra Name: {}, Enrollment Session Year: {}, Exam Center ID: {}, Student Class ID: {}. Total students found: {}", vigyanKendraName, enrollmentSession.getYear(), examCenterId, studentClassId, studentIds.size());
                for (Long studentId : studentIds) {
                    RollUpdateContext rollUpdateContext = new RollUpdateContext();
                    rollUpdateContext.setStudentId(studentId);
                    rollUpdateContext.setNo(String.format("%04d", rollNumber));
                    rollNumber++;
                    rollUpdateContexts.add(rollUpdateContext);
                    ++count;
                }
                studentBatchPersistenceService.saveStudentsInBatches(rollUpdateContexts);
                rollNumberMap.put(vigyanKendraId.toString(), count);
            }
        }
    }
}
