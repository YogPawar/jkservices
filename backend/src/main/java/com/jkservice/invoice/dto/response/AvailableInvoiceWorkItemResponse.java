package com.jkservice.invoice.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AvailableInvoiceWorkItemResponse(
    Long id,
    Long workEntryId,
    LocalDate workDate,
    String location,
    String description,
    BigDecimal quantity,
    BigDecimal amount) {}
