package kr.co.taskflowweb.domain.favorite.repository;

import kr.co.taskflowweb.domain.favorite.entity.UserFavoriteProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserFavoriteProjectRepository extends JpaRepository<UserFavoriteProject, Long> {

    List<UserFavoriteProject> findAllByUserIdOrderBySortOrder(Long userId);

    Optional<UserFavoriteProject> findByUserIdAndProjectId(Long userId, Long projectId);

    boolean existsByUserIdAndProjectId(Long userId, Long projectId);

    void deleteByUserIdAndProjectId(Long userId, Long projectId);
}
