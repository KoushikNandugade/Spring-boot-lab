package com.devconnect.DevConnect.dto.project;

import jakarta.validation.constraints.*;

import java.util.List;

// POST and PUT accept the same complete project profile.
public record CreateProjectRequest(
        @NotBlank @Size(max = 255) String projectTitle,
        @NotBlank @Size(max = 255) String projectDescription,
        @NotNull @Positive Long projectOwnerId,
        @Size(max = 255) String gitHubUrl,
        List<@NotBlank @Size(max = 255) String> skills,
        List<@NotNull @Positive Long> techStackIds,
        List<@NotNull @Positive Long> memberIds
) {}
