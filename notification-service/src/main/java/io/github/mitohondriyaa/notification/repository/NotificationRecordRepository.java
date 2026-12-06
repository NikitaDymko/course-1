package io.github.mitohondriyaa.notification.repository;

import io.github.mitohondriyaa.notification.model.NotificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRecordRepository extends JpaRepository<NotificationRecord, Long> {
    List<NotificationRecord> findByOrderNumberOrderByIdAsc(String orderNumber);
}
