package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class SkillLookup {

    private final SkillRepository skillRepository;

    SkillLookup(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    List<Skill> resolve(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        List<Long> uniqueIds = ids.stream().distinct().toList();
        Map<Long, Skill> skills = skillRepository.findAllById(uniqueIds).stream()
                .collect(Collectors.toMap(Skill::getId, Function.identity()));
        return uniqueIds.stream().map(id -> {
            Skill skill = skills.get(id);
            if (skill == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill " + id + " was not found");
            }
            return skill;
        }).toList();
    }
}
