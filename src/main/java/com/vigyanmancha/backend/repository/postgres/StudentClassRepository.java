package com.vigyanmancha.backend.repository.postgres;

import com.vigyanmancha.backend.domain.postgres.StudentClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudentClassRepository extends JpaRepository<StudentClass, Long> {
    @Query("SELECT sc.id FROM StudentClass sc")
    List<Long> findAllIds();
}
