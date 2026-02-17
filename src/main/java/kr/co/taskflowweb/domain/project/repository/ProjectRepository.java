package kr.co.taskflowweb.domain.project.repository;

import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findAllByWorkspaceIdAndStatusNot(Long workspaceId, ProjectStatus status);

    Optional<Project> findByIdAndStatusNot(Long id, ProjectStatus status);
}
