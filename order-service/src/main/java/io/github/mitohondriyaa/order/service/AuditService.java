package io.github.mitohondriyaa.order.service;

import io.github.mitohondriyaa.order.dto.PageResponse;
import io.github.mitohondriyaa.order.model.AuditLogEntry;
import io.github.mitohondriyaa.order.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Журнал действий: фиксирует сотрудника или сервис, инициировавший операцию.
 */
@Service
@RequiredArgsConstructor
public class AuditService {
    private static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository auditLogRepository;

    public void log(Long orderId, String action, String performedBy, String details) {
        AuditLogEntry entry = new AuditLogEntry();
        entry.setOrderId(orderId);
        entry.setAction(action);
        entry.setPerformedBy(performedBy);
        entry.setPerformedAt(LocalDateTime.now());
        entry.setDetails(details);

        auditLogRepository.save(entry);
    }

    public PageResponse<AuditLogEntry> getAll(int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<AuditLogEntry> entries = auditLogRepository.findAllByOrderByPerformedAtDesc(pageable);
        return PageResponse.of(entries, entry -> entry);
    }

    public List<AuditLogEntry> getByOrder(Long orderId) {
        return auditLogRepository.findByOrderIdOrderByPerformedAtDesc(orderId);
    }

    private Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "performedAt"));
    }
}
