package kr.co.taskflowweb.domain.todo.controller;

import jakarta.validation.Valid;
import kr.co.taskflowweb.domain.todo.dto.*;
import kr.co.taskflowweb.domain.todo.service.TodoService;
import kr.co.taskflowweb.global.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/todos")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @PostMapping
    public ApiResponse<TodoResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody TodoCreateRequest request) {
        return ApiResponse.ok(todoService.create(userDetails.getUsername(), request));
    }

    @GetMapping
    public ApiResponse<List<TodoResponse>> getByProject(@RequestParam Long projectId) {
        return ApiResponse.ok(todoService.getByProject(projectId));
    }

    @PutMapping("/{id}")
    public ApiResponse<TodoResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody TodoUpdateRequest request) {
        return ApiResponse.ok(todoService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        todoService.delete(id);
        return ApiResponse.ok();
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<TodoResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody TodoStatusUpdateRequest request) {
        return ApiResponse.ok(todoService.updateStatus(id, request));
    }

    @PutMapping("/reorder")
    public ApiResponse<Void> reorder(@Valid @RequestBody TodoReorderRequest request) {
        todoService.reorder(request);
        return ApiResponse.ok();
    }
}
