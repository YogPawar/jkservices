
package com.jkservice.work.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Work subtype details configured under a work type")
public record WorkSubtypeResponse(

        @Schema(description = "Unique work subtype ID", example = "1")
        Long id,

        @Schema(description = "Business ID to which the subtype belongs", example = "10")
        Long businessId,

        @Schema(description = "Parent work type ID", example = "1")
        Long workTypeId,

        @Schema(description = "Work subtype name", example = "Tractor Work")
        String name,

        @Schema(description = "Whether the work subtype is active", example = "true")
        boolean active) {}
