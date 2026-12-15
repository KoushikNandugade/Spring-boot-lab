package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;

import java.util.List;

// Null fields are skipped. An empty skillIds list clears the skill assignments.
public record UpdateDeveloperRequest(
        @Size(min = 2, max = 100) @Pattern(regexp = "(?s).*\\S.*") String name,
        @Email @Size(max = 100) @Pattern(regexp = "(?s).*\\S.*") String email,
        @Pattern(regexp = "\\+[1-9]\\d{0,2}-\\d{5,16}") String phoneNumber,
        @Size(max = 1000) @Pattern(regexp = "(?s).*\\S.*") String bio,
        @DecimalMin("0") @DecimalMax("60") Double yearsOfExperience,
        @Size(max = 255) String city,
        @Size(max = 255) String githubUrl,
        @Size(max = 255) String linkedInUrl,
        List<@NotNull @Positive Long> skillIds
) {}
