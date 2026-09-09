package com.vigyanmancha.backend.service;

import com.vigyanmancha.backend.domain.postgres.Student;
import com.vigyanmancha.backend.repository.postgres.StudentRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
@Slf4j
public class StudentBatchPersistenceService {
    private final StudentRepository studentRepository;

    @Transactional
    public void saveStudentsInBatches(Iterable<Student> students) {
        this.studentRepository.saveAll(students);
        this.studentRepository.flush();
    }
}
