package com.platform.apiservice.controller;

import com.platform.apiservice.dto.ActivityHistoryResponse;
import com.platform.apiservice.dto.ApplicationAuthentifiee;
import com.platform.apiservice.security.ApiKeyInterceptor;
import com.platform.apiservice.service.ActivityHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/history")
@RequiredArgsConstructor
public class ActivityHistoryController {

    private final ActivityHistoryService historyService;

    @GetMapping
    public List<ActivityHistoryResponse> lister(
            @RequestAttribute(ApiKeyInterceptor.ATTRIBUT_APPLICATION)
            ApplicationAuthentifiee application) {
        return historyService.lister(application.id());
    }
}
