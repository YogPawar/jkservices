
package com.jkservice.work.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@Schema(description = "Individual work item included in a farmer work entry")
public record WorkEntryItemRequest(

        @NotBlank(message = "Work type is required")
        @Size(max = 100, message = "Work type cannot exceed 100 characters")
        @Schema(
                description = "Name of the work type",
                example = "Nangarin",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String workType,

        @Size(max = 100, message = "Work subtype cannot exceed 100 characters")
        @Schema(
                description = "Optional name of the work subtype",
                example = "Tractor",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED)
        String workSubtype,

        @NotNull(message = "Total work quantity is required")
        @DecimalMin(value = "0.001", message = "Total work quantity must be greater than zero")
        @Digits(
                integer = 11,
                fraction = 3,
                message = "Total work quantity can have up to 11 integer digits and 3 decimal places")
        @Schema(
                description = "Flexible numeric quantity of work performed",
                example = "12.500",
                requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal totalWork,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(
                integer = 12,
                fraction = 2,
                message = "Amount can have up to 12 integer digits and 2 decimal places")
        @Schema(
                description = "Manually entered amount for this work item",
                example = "2500.00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal amount) {}
