package com.platform.apiservice.controller;

import com.platform.apiservice.dto.ActivityHistoryResponse;
import com.platform.apiservice.service.ActivityHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/history")
@RequiredArgsConstructor
public class AdminActivityHistoryController {

    private final ActivityHistoryService historyService;

    @GetMapping
    public List<ActivityHistoryResponse> getAllHistory() {
        return historyService.listerToutes();
    }
}
