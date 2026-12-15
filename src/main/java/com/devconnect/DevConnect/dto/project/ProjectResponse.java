package com.devconnect.DevConnect.dto.project;

import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponse(
        Long projectId,
        String projectTitle,
        String projectDescription,
        Long projectOwnerId,
        String gitHubUrl,
        List<String> skills,
        List<Long> techStackIds,
        List<Long> memberIds,
        LocalDateTime projectCreatedAt
) {}
