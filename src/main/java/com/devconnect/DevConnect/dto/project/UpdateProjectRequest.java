package com.devconnect.DevConnect.dto.project;

import jakarta.validation.constraints.*;

import java.util.List;

// Null fields are skipped. Empty lists clear the corresponding assignments.
public record UpdateProjectRequest(
        @Size(max = 255) @Pattern(regexp = "(?s).*\\S.*") String projectTitle,
        @Size(max = 255) @Pattern(regexp = "(?s).*\\S.*") String projectDescription,
        @Positive Long projectOwnerId,
        @Size(max = 255) String gitHubUrl,
        List<@NotBlank @Size(max = 255) String> skills,
        List<@NotNull @Positive Long> techStackIds,
        List<@NotNull @Positive Long> memberIds
) {}
