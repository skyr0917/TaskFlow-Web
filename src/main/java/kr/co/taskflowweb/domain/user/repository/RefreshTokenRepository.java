package kr.co.taskflowweb.domain.user.repository;

import kr.co.taskflowweb.domain.user.entity.RefreshToken;
import kr.co.taskflowweb.domain.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    void deleteByUser(User user);

    void deleteByToken(String token);
}
