
package com.jkservice.work.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Work type details configured for a business")
public record WorkTypeResponse(

        @Schema(description = "Unique work type ID", example = "1")
        Long id,

        @Schema(description = "Business ID to which the work type belongs", example = "10")
        Long businessId,

        @Schema(description = "Work type name", example = "Nangarin")
        String name,

        @Schema(description = "Whether the work type is active", example = "true")
        boolean active) {}
