        package com.jkservice.work.dto.request;

        import io.swagger.v3.oas.annotations.media.Schema;
        import jakarta.validation.Valid;
        import jakarta.validation.constraints.NotEmpty;
        import jakarta.validation.constraints.NotNull;
        import jakarta.validation.constraints.PastOrPresent;
        import jakarta.validation.constraints.Positive;
        import jakarta.validation.constraints.Size;
        import java.time.LocalDate;
        import java.util.List;

        @Schema(description = "Request to create a work entry for a farmer")
        public record WorkEntryRequest(
            @NotNull(message = "Farmer ID is required")
                @Positive(message = "Farmer ID must be positive")
                @Schema(
                    description = "ID of the farmer for whom work is recorded",
                    example = "15",
                    requiredMode = Schema.RequiredMode.REQUIRED)
                Long farmerId,
            @NotNull(message = "Work date is required")
                @PastOrPresent(message = "Work date cannot be in the future")
                @Schema(
                    description = "Date on which the work was performed",
                    example = "2026-12-19",
                    requiredMode = Schema.RequiredMode.REQUIRED)
                LocalDate workDate,
            @Size(max = 255, message = "Work location cannot exceed 255 characters")
                @Schema(
                    description = "Location where the work was performed",
                    example = "Village - Wagholi")
                String location,
            @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
                @Schema(
                    description = "Optional notes about this work entry",
                    example = "Completed work for the morning session")
                String notes,
            @NotEmpty(message = "At least one work item is required")
                @Size(max = 100, message = "A work entry cannot contain more than 100 work items")
                @Valid
                @Schema(
                    description = "List of work items included in this entry",
                    requiredMode = Schema.RequiredMode.REQUIRED)
                List<WorkEntryItemRequest> items) {}
