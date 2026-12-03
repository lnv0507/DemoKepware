package com.udc.demo.dto;

public record SignalReadingExportResult(
        long sourceRows,
        long exportedRows,
        long rejectedRows,
        String appliedExpression
) {
}