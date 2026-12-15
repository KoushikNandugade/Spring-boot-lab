package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Project> findForUpdateByProjectId(Long projectId);

    @Query("""
            SELECT p FROM Project p
            WHERE EXISTS (
                SELECT tagged.projectId FROM Project tagged JOIN tagged.skills label
                WHERE tagged = p AND LOWER(label) = LOWER(:skill)
            ) OR EXISTS (
                SELECT stacked.projectId FROM Project stacked JOIN stacked.techStack s
                WHERE stacked = p AND LOWER(s.name) = LOWER(:skill)
            )
            """)
    List<Project> getProjectBySkill(@Param("skill") String skill);

    @Query("""
            SELECT p FROM Project p
            WHERE p.projectOwner.id = :developerId OR EXISTS (
                SELECT m.id FROM ProjectMember m
                WHERE m.project = p AND m.developer.id = :developerId
            )
            """)
    List<Project> getProjectByDeveloperId(@Param("developerId") Long developerId);
}
