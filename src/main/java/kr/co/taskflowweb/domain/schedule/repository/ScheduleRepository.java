package kr.co.taskflowweb.domain.schedule.repository;

import kr.co.taskflowweb.domain.schedule.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findAllByUserId(Long userId);

    List<Schedule> findAllByUserIdAndStartTimeBetween(Long userId, LocalDateTime start, LocalDateTime end);

    List<Schedule> findAllByNotifiedFalseAndStartTimeBefore(LocalDateTime time);
}
