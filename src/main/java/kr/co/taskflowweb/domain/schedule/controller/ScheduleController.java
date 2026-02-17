package kr.co.taskflowweb.domain.schedule.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.schedule.dto.ScheduleCreateRequest;
import kr.co.taskflowweb.domain.schedule.dto.ScheduleResponse;
import kr.co.taskflowweb.domain.schedule.dto.ScheduleUpdateRequest;
import kr.co.taskflowweb.domain.schedule.service.ScheduleService;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @PostMapping
    public ApiResponse<ScheduleResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ScheduleCreateRequest request) {
        return ApiResponse.ok(scheduleService.create(userDetails.getUsername(), request));
    }

    @GetMapping
    public ApiResponse<List<ScheduleResponse>> getMySchedules(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ApiResponse.ok(scheduleService.getByUser(userDetails.getUsername()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ScheduleResponse> getById(@PathVariable Long id) {
        return ApiResponse.ok(scheduleService.getById(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<ScheduleResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleUpdateRequest request) {
        return ApiResponse.ok(scheduleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        scheduleService.delete(id);
        return ApiResponse.ok();
    }

    @GetMapping("/range")
    public ApiResponse<List<ScheduleResponse>> getByRange(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        return ApiResponse.ok(scheduleService.getByDateRange(userDetails.getUsername(), start, end));
    }
}
