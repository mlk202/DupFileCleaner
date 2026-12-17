package com.dupfilecleaner.server.controller;

import com.dupfilecleaner.server.config.AuthInterceptor;
import com.dupfilecleaner.server.dto.ReportRequest;
import com.dupfilecleaner.server.dto.ReportResponse;
import com.dupfilecleaner.server.dto.StatsResponse;
import com.dupfilecleaner.server.entity.User;
import com.dupfilecleaner.server.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Uygulamaların rapor gönderdiği ve panelin veri çektiği uç noktalar. */
@RestController
@RequestMapping("/api")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse create(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user,
                                 @Valid @RequestBody ReportRequest request) {
        return reportService.save(user, request);
    }

    @GetMapping("/reports")
    public List<ReportResponse> list(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return reportService.list(user);
    }

    @GetMapping("/stats")
    public StatsResponse stats(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return reportService.stats(user);
    }
}
