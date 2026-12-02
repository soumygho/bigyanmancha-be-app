package com.vigyanmancha.backend.service;

import com.vigyanmancha.backend.domain.postgres.Student;
import com.vigyanmancha.backend.repository.postgres.StudentRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
@Slf4j
public class StudentBatchPersistenceService {
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public void saveStudentsInBatches(List<RollUpdateContext> rollUpdateContexts) {
        log.info("Saving {} students in batches", rollUpdateContexts.size());
        // Implementation for saving students in batches
        String sql = "UPDATE student SET num = ? WHERE id = ?";
        jdbcTemplate.batchUpdate(sql, rollUpdateContexts, 100, (ps, context) -> {
            ps.setString(1, context.getNo());
            ps.setLong(2, context.getStudentId());
        });
    }
}
