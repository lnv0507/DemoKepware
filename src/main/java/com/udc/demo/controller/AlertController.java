package com.udc.demo.controller;

import com.udc.demo.dto.alert.AlertActionRequest;
import com.udc.demo.dto.alert.AlertResponse;
import com.udc.demo.enums.AlertStatus;
import com.udc.demo.service.alert.AlertService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    public List<AlertResponse> getAlerts(
            @RequestParam(required = false)
            AlertStatus status
    ) {
        if (status == null) {
            return alertService.getAll();
        }

        return alertService.getByStatus(status);
    }

    @GetMapping("/{alertId}")
    public AlertResponse getById(
            @PathVariable UUID alertId
    ) {
        return alertService.getById(alertId);
    }

    @PutMapping("/{alertId}/acknowledge")
    public AlertResponse acknowledge(
            @PathVariable UUID alertId,
            @Valid
            @RequestBody AlertActionRequest request
    ) {
        return alertService.acknowledge(
                alertId,
                request.username()
        );
    }

    @PutMapping("/{alertId}/resolve")
    public AlertResponse resolve(
            @PathVariable UUID alertId,
            @Valid
            @RequestBody AlertActionRequest request
    ) {
        return alertService.resolve(
                alertId,
                request.username()
        );
    }
}