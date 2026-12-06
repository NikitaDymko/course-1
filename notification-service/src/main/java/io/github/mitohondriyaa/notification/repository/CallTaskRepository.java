package io.github.mitohondriyaa.notification.repository;

import io.github.mitohondriyaa.notification.model.CallTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CallTaskRepository extends JpaRepository<CallTask, Long> {
    List<CallTask> findByOrderNumberOrderByIdAsc(String orderNumber);
}
