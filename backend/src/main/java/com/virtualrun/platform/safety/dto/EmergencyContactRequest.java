package com.virtualrun.platform.safety.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EmergencyContactRequest(
        @NotBlank(message = "Contact name is required.")
        @Size(max = 120, message = "Contact name must not exceed 120 characters.")
        String contactName,

        @NotBlank(message = "Relationship is required.")
        @Size(max = 60, message = "Relationship must not exceed 60 characters.")
        String relationship,

        @NotBlank(message = "Phone number is required.")
        @Pattern(
                regexp = "^[+]?[0-9\\s()-]{6,25}$",
                message = "Enter a valid phone number (6-25 digits/symbols)."
        )
        String phoneNumber,

        Boolean primary
) {
}
