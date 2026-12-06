package io.github.mitohondriyaa.order.repository;

import io.github.mitohondriyaa.order.model.AuditLogEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLogEntry, Long> {
    List<AuditLogEntry> findAllByOrderByPerformedAtDesc();
    Page<AuditLogEntry> findAllByOrderByPerformedAtDesc(Pageable pageable);
    List<AuditLogEntry> findByOrderIdOrderByPerformedAtDesc(Long orderId);
}
