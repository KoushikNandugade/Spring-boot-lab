package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillLookup skillLookup;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository,
                              SkillLookup skillLookup) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillLookup = skillLookup;
    }

    @Override
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public ProjectResponse getProjectById(Long projectId) {
        return projectRepository.findById(projectId).map(this::toResponse)
                .orElseThrow(() -> projectNotFound(projectId));
    }

    @Override
    public List<ProjectResponse> getProjectBySkill(String skill) {
        return projectRepository.getProjectBySkill(skill.strip()).stream().map(this::toResponse).toList();
    }

    @Override
    public List<ProjectResponse> getProjectByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw developerNotFound(developerId);
        }
        return projectRepository.getProjectByDeveloperId(developerId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        return saveProject(new Project(), request);
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, CreateProjectRequest request) {
        return saveProject(findForUpdate(projectId), request);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, UpdateProjectRequest request) {
        Project project = findForUpdate(projectId);

        if (request.projectTitle() != null) {
            project.setProjectTitle(request.projectTitle());
        }
        if (request.projectDescription() != null) {
            project.setProjectDescription(request.projectDescription());
        }
        if (request.projectOwnerId() != null) {
            project.setProjectOwner(findDeveloper(request.projectOwnerId()));
        }
        if (request.gitHubUrl() != null) {
            project.setGitHubUrl(request.gitHubUrl());
        }
        if (request.skills() != null) {
            project.setSkills(request.skills());
        }
        if (request.techStackIds() != null) {
            project.setTechStack(skillLookup.resolve(request.techStackIds()));
        }
        if (request.memberIds() != null) {
            replaceMembers(project, request.memberIds());
        }
        return toResponse(projectRepository.save(project));
    }

    private ProjectResponse saveProject(Project project, CreateProjectRequest request) {
        project.setProjectTitle(request.projectTitle());
        project.setProjectDescription(request.projectDescription());
        project.setProjectOwner(findDeveloper(request.projectOwnerId()));
        project.setGitHubUrl(request.gitHubUrl());
        project.setSkills(request.skills() == null ? List.of() : request.skills());
        project.setTechStack(skillLookup.resolve(request.techStackIds()));
        replaceMembers(project, request.memberIds() == null ? List.of() : request.memberIds());
        return toResponse(projectRepository.save(project));
    }

    private void replaceMembers(Project project, List<Long> memberIds) {
        Set<Long> requested = new LinkedHashSet<>(memberIds);
        if (requested.size() != memberIds.size()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A developer can only be a member once per project");
        }

        List<ProjectMember> members = project.getMembers();
        members.removeIf(member -> !requested.contains(member.getDeveloper().getId()));
        Set<Long> existing = members.stream().map(member -> member.getDeveloper().getId())
                .collect(Collectors.toCollection(HashSet::new));
        for (Long developerId : requested) {
            if (!existing.contains(developerId)) {
                ProjectMember member = new ProjectMember();
                member.setProject(project);
                member.setDeveloper(findDeveloper(developerId));
                member.setRole(ProjectMemberRole.MEMBER);
                members.add(member);
            }
        }
    }

    private Project findForUpdate(Long projectId) {
        return projectRepository.findForUpdateByProjectId(projectId)
                .orElseThrow(() -> projectNotFound(projectId));
    }

    private Developer findDeveloper(Long developerId) {
        return developerRepository.findById(developerId).orElseThrow(() -> developerNotFound(developerId));
    }

    private ResponseStatusException projectNotFound(Long projectId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Project " + projectId + " was not found");
    }

    private ResponseStatusException developerNotFound(Long developerId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer " + developerId + " was not found");
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getProjectId(), project.getProjectTitle(), project.getProjectDescription(),
                project.getProjectOwner().getId(), project.getGitHubUrl(), List.copyOf(project.getSkills()),
                project.getTechStack().stream().map(Skill::getId).sorted().toList(),
                project.getMembers().stream().map(member -> member.getDeveloper().getId()).sorted().toList(),
                project.getProjectCreatedAt()
        );
    }
}
