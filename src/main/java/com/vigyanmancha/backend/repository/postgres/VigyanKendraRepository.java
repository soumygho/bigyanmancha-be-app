package com.vigyanmancha.backend.repository.postgres;

import com.vigyanmancha.backend.domain.postgres.VigyanKendraDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VigyanKendraRepository extends JpaRepository<VigyanKendraDetails, Long> {
    Optional<VigyanKendraDetails> findByCode(String code);

    @Query("SELECT v.name FROM VigyanKendraDetails v WHERE v.id = :id")
    String findNameById(@Param("id") Long id);
}