package com.udc.demo.controller;

import com.udc.demo.dto.alert.AlertRuleRequest;
import com.udc.demo.dto.alert.AlertRuleResponse;
import com.udc.demo.service.alert.AlertRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/alert-rules")
@RequiredArgsConstructor
public class AssetAlertRuleController {

    private final AlertRuleService alertRuleService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertRuleResponse create(
            @Valid
            @RequestBody AlertRuleRequest request
    ) {
        return alertRuleService.create(request);
    }

    @PutMapping("/{ruleId}")
    public AlertRuleResponse update(
            @PathVariable UUID ruleId,
            @Valid
            @RequestBody AlertRuleRequest request
    ) {
        return alertRuleService.update(ruleId, request);
    }

    @DeleteMapping("/{ruleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID ruleId
    ) {
        alertRuleService.delete(ruleId);
    }

    @GetMapping("/{ruleId}")
    public AlertRuleResponse getById(
            @PathVariable UUID ruleId
    ) {
        return alertRuleService.getById(ruleId);
    }
}