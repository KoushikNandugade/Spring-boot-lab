package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillLookup skillLookup;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillLookup skillLookup) {
        this.developerRepository = developerRepository;
        this.skillLookup = skillLookup;
    }

    @Override
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public DeveloperResponse getDeveloperById(Long id) {
        return developerRepository.findById(id).map(this::toResponse).orElseThrow(() -> notFound(id));
    }

    @Override
    public List<DeveloperResponse> getDeveloperBySkill(String skill) {
        return developerRepository.getDeveloperBySkill(skill.strip()).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        return saveProfile(new Developer(), request);
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, CreateDeveloperRequest request) {
        return saveProfile(findForUpdate(id), request);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest request) {
        Developer developer = findForUpdate(id);

        if (request.name() != null) {
            developer.setName(request.name());
        }
        if (request.email() != null) {
            developer.setEmail(request.email());
        }
        if (request.phoneNumber() != null) {
            developer.setPhoneNumber(request.phoneNumber());
        }
        if (request.bio() != null) {
            developer.setBio(request.bio());
        }
        if (request.yearsOfExperience() != null) {
            developer.setYearsOfExperience(request.yearsOfExperience());
        }
        if (request.city() != null) {
            developer.setCity(request.city());
        }
        if (request.githubUrl() != null) {
            developer.setGithubInURL(request.githubUrl());
        }
        if (request.linkedInUrl() != null) {
            developer.setLinkedInURL(request.linkedInUrl());
        }
        if (request.skillIds() != null) {
            developer.setSkills(skillLookup.resolve(request.skillIds()));
            developer.markUpdated();
        }
        return save(developer);
    }

    private DeveloperResponse saveProfile(Developer developer, CreateDeveloperRequest request) {
        developer.setName(request.name());
        developer.setEmail(request.email());
        developer.setPhoneNumber(request.phoneNumber());
        developer.setBio(request.bio());
        developer.setYearsOfExperience(request.yearsOfExperience());
        developer.setCity(request.city());
        developer.setGithubInURL(request.githubUrl());
        developer.setLinkedInURL(request.linkedInUrl());
        developer.setSkills(skillLookup.resolve(request.skillIds()));
        if (developer.getId() != null) {
            developer.markUpdated();
        }
        return save(developer);
    }

    private DeveloperResponse save(Developer developer) {
        try {
            // PostgreSQL's unique constraints also cover simultaneous requests.
            return toResponse(developerRepository.saveAndFlush(developer));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "23505".equals(violation.getSQLState())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email or phone number already in use");
            }
            throw exception;
        }
    }

    private Developer findForUpdate(Long id) {
        return developerRepository.findForUpdateById(id).orElseThrow(() -> notFound(id));
    }

    private ResponseStatusException notFound(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer " + id + " was not found");
    }

    private DeveloperResponse toResponse(Developer developer) {
        return new DeveloperResponse(
                developer.getId(), developer.getName(), developer.getEmail(), developer.getPhoneNumber(),
                developer.getBio(), developer.getYearsOfExperience(), developer.getCity(),
                developer.getGithubInURL(), developer.getLinkedInURL(),
                developer.getSkills().stream().map(Skill::getId).sorted().toList(),
                developer.getCreatedAt(), developer.getUpdatedAt()
        );
    }
}
