package io.github.mitohondriyaa.notification.controller;

import io.github.mitohondriyaa.notification.dto.PageResponse;
import io.github.mitohondriyaa.notification.model.CallTask;
import io.github.mitohondriyaa.notification.model.NotificationRecord;
import io.github.mitohondriyaa.notification.service.NotificationJournalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/notification")
public class NotificationController {
    private final NotificationJournalService journalService;

    @GetMapping("/journal")
    @ResponseStatus(HttpStatus.OK)
    public PageResponse<NotificationRecord> getJournal(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return journalService.getJournal(page, size);
    }

    @GetMapping("/journal/{orderNumber}")
    @ResponseStatus(HttpStatus.OK)
    public List<NotificationRecord> getJournalByOrder(@PathVariable String orderNumber) {
        return journalService.getJournalByOrder(orderNumber);
    }

    @GetMapping("/call-tasks")
    @ResponseStatus(HttpStatus.OK)
    public PageResponse<CallTask> getCallTasks(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return journalService.getCallTasks(page, size);
    }
}
