
package com.qaryati.villagename;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VillageNameRequest(

        @NotNull(message = "Village ID is required")
        Long villageId,

        @NotBlank(message = "Village name is required")
        @Size(max = 150, message = "Name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Name type is required")
        @Size(max = 30, message = "Name type must not exceed 30 characters")
        String nameType,

        Long sourceId

) {
}
