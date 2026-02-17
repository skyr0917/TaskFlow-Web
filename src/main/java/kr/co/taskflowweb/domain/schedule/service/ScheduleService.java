package kr.co.taskflowweb.domain.schedule.service;

import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.schedule.dto.ScheduleCreateRequest;
import kr.co.taskflowweb.domain.schedule.dto.ScheduleResponse;
import kr.co.taskflowweb.domain.schedule.dto.ScheduleUpdateRequest;
import kr.co.taskflowweb.domain.schedule.entity.Schedule;
import kr.co.taskflowweb.domain.schedule.repository.ScheduleRepository;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Transactional
    public ScheduleResponse create(String email, ScheduleCreateRequest request) {
        User user = getUserByEmail(email);
        Project project = getProject(request.projectId());

        if (request.endTime().isBefore(request.startTime())) {
            throw new BusinessException(ErrorCode.INVALID_SCHEDULE_TIME);
        }

        Schedule schedule = Schedule.builder()
                .user(user)
                .project(project)
                .title(request.title())
                .description(request.description())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .allDay(request.allDay())
                .notifyBefore(request.notifyBefore())
                .build();
        scheduleRepository.save(schedule);

        return ScheduleResponse.from(schedule);
    }

    @Transactional
    public ScheduleResponse update(Long scheduleId, ScheduleUpdateRequest request) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SCHEDULE_NOT_FOUND));

        LocalDateTime startTime = request.startTime() != null ? request.startTime() : schedule.getStartTime();
        LocalDateTime endTime = request.endTime() != null ? request.endTime() : schedule.getEndTime();
        if (endTime.isBefore(startTime)) {
            throw new BusinessException(ErrorCode.INVALID_SCHEDULE_TIME);
        }

        schedule.update(request.title(), request.description(), request.startTime(),
                request.endTime(), request.allDay(), request.notifyBefore());
        return ScheduleResponse.from(schedule);
    }

    @Transactional
    public void delete(Long scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SCHEDULE_NOT_FOUND));
        scheduleRepository.delete(schedule);
    }

    public ScheduleResponse getById(Long scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SCHEDULE_NOT_FOUND));
        return ScheduleResponse.from(schedule);
    }

    public List<ScheduleResponse> getByUser(String email) {
        User user = getUserByEmail(email);
        return scheduleRepository.findAllByUserId(user.getId()).stream()
                .map(ScheduleResponse::from)
                .toList();
    }

    public List<ScheduleResponse> getByDateRange(String email, LocalDateTime start, LocalDateTime end) {
        User user = getUserByEmail(email);
        return scheduleRepository.findAllByUserIdAndStartTimeBetween(user.getId(), start, end).stream()
                .map(ScheduleResponse::from)
                .toList();
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findByIdAndStatusNot(projectId, ProjectStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
    }
}
