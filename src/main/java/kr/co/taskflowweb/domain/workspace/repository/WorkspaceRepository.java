package kr.co.taskflowweb.domain.workspace.repository;

import kr.co.taskflowweb.domain.workspace.entity.Workspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {

    @Query("SELECT w FROM Workspace w JOIN WorkspaceMember wm ON wm.workspace = w " +
           "WHERE wm.user.id = :userId AND w.deleted = false")
    List<Workspace> findAllByMemberUserId(@Param("userId") Long userId);

    Optional<Workspace> findByIdAndDeletedFalse(Long id);

    Optional<Workspace> findByDepartmentIdAndDeletedFalse(Long departmentId);
}
