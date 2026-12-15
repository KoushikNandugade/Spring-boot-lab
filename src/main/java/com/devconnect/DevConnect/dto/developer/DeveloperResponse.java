package com.devconnect.DevConnect.dto.developer;

import java.time.LocalDateTime;
import java.util.List;

public record DeveloperResponse(
        Long id,
        String name,
        String email,
        String phoneNumber,
        String bio,
        Double yearsOfExperience,
        String city,
        String githubUrl,
        String linkedInUrl,
        List<Long> skillIds,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
