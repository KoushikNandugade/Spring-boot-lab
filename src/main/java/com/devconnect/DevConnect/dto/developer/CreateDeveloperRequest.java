package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;

import java.util.List;

// POST and PUT accept the same complete developer profile.
public record CreateDeveloperRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Pattern(regexp = "\\+[1-9]\\d{0,2}-\\d{5,16}") String phoneNumber,
        @NotBlank @Size(max = 1000) String bio,
        @NotNull @DecimalMin("0") @DecimalMax("60") Double yearsOfExperience,
        @Size(max = 255) String city,
        @Size(max = 255) String githubUrl,
        @Size(max = 255) String linkedInUrl,
        List<@NotNull @Positive Long> skillIds
) {}
