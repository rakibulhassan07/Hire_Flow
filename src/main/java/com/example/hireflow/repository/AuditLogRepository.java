package com.example.hireflow.repository;

import com.example.hireflow.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    Page<AuditLog> findAllByTargetTypeOrderByCreatedAtDescIdDesc(String targetType, Pageable pageable);

    Page<AuditLog> findAllByTargetTypeAndTargetIdOrderByCreatedAtDescIdDesc(String targetType, Long targetId, Pageable pageable);

    long deleteByCreatedAtBefore(Instant cutoff);

    @Query("SELECT a.id FROM AuditLog a ORDER BY a.createdAt DESC, a.id DESC")
    List<Long> findLatestIds(Pageable pageable);

    @Modifying
    @Query("DELETE FROM AuditLog a WHERE a.id NOT IN :keepIds")
    int deleteAllByIdNotIn(@Param("keepIds") Collection<Long> keepIds);
}
