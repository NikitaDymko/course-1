package io.github.mitohondriyaa.notification.service;

import io.github.mitohondriyaa.notification.dto.PageResponse;
import io.github.mitohondriyaa.notification.model.CallTask;
import io.github.mitohondriyaa.notification.model.NotificationRecord;
import io.github.mitohondriyaa.notification.repository.CallTaskRepository;
import io.github.mitohondriyaa.notification.repository.NotificationRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Журнал уведомлений и задачи на обзвон клиентов.
 * Хранятся в MySQL (таблицы {@code t_notification_records} и {@code t_call_tasks}).
 */
@Service
@RequiredArgsConstructor
public class NotificationJournalService {
    private static final int MAX_PAGE_SIZE = 100;

    private final NotificationRecordRepository notificationRecordRepository;
    private final CallTaskRepository callTaskRepository;

    @Transactional
    public void addRecord(NotificationRecord record) {
        notificationRecordRepository.save(record);
    }

    @Transactional(readOnly = true)
    public List<NotificationRecord> getJournal() {
        return notificationRecordRepository.findAll();
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationRecord> getJournal(int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<NotificationRecord> records = notificationRecordRepository.findAll(pageable);
        return PageResponse.of(records, record -> record);
    }

    @Transactional
    public void addCallTask(CallTask task) {
        callTaskRepository.save(task);
    }

    @Transactional(readOnly = true)
    public List<CallTask> getCallTasks() {
        return callTaskRepository.findAll();
    }

    @Transactional(readOnly = true)
    public PageResponse<CallTask> getCallTasks(int page, int size) {
        Pageable pageable = pageable(page, size);
        Page<CallTask> tasks = callTaskRepository.findAll(pageable);
        return PageResponse.of(tasks, task -> task);
    }

    @Transactional(readOnly = true)
    public List<NotificationRecord> getJournalByOrder(String orderNumber) {
        return notificationRecordRepository.findByOrderNumberOrderByIdAsc(orderNumber);
    }

    private Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "id"));
    }
}
