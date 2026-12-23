package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record LendingDeskProfileReplaceRequest(
        @NotBlank(message = "deskName is required")
        @Size(min = 2, max = 100, message = "deskName must be between 2 and 100 characters")
        String deskName,

        @NotBlank(message = "email is required")
        @Email(message = "email must be valid")
        @Size(max = 254, message = "email must be at most 254 characters")
        String email,

        @NotBlank(message = "equipmentSummary is required")
        @Size(min = 5, max = 1000, message = "equipmentSummary must be between 5 and 1000 characters")
        String equipmentSummary,

        @NotNull(message = "supportedCategories is required")
        @Size(max = 10, message = "supportedCategories must contain at most 10 tags")
        List<@NotBlank(message = "category must not be blank") @Size(min = 1, max = 40, message = "category must be between 1 and 40 characters") String> supportedCategories
) {
}
