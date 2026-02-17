package kr.co.taskflowweb.domain.todo.service;

import kr.co.taskflowweb.domain.project.entity.Project;
import kr.co.taskflowweb.domain.project.entity.ProjectStatus;
import kr.co.taskflowweb.domain.project.repository.ProjectRepository;
import kr.co.taskflowweb.domain.todo.dto.*;
import kr.co.taskflowweb.domain.todo.entity.TodoItem;
import kr.co.taskflowweb.domain.todo.repository.TodoItemRepository;
import kr.co.taskflowweb.domain.user.entity.User;
import kr.co.taskflowweb.domain.user.repository.UserRepository;
import kr.co.taskflowweb.global.error.BusinessException;
import kr.co.taskflowweb.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TodoService {

    private final TodoItemRepository todoItemRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Transactional
    public TodoResponse create(String email, TodoCreateRequest request) {
        User user = getUserByEmail(email);
        Project project = getProject(request.projectId());

        int maxOrder = todoItemRepository.findAllByProjectIdOrderBySortOrder(project.getId())
                .stream().mapToInt(t -> t.getSortOrder() != null ? t.getSortOrder() : 0).max().orElse(0);

        TodoItem todoItem = TodoItem.builder()
                .user(user)
                .project(project)
                .title(request.title())
                .description(request.description())
                .sortOrder(maxOrder + 1)
                .build();
        todoItemRepository.save(todoItem);

        return TodoResponse.from(todoItem);
    }

    @Transactional
    public TodoResponse update(Long todoId, TodoUpdateRequest request) {
        TodoItem todoItem = todoItemRepository.findById(todoId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TODO_NOT_FOUND));
        todoItem.update(request.title(), request.description());
        return TodoResponse.from(todoItem);
    }

    @Transactional
    public TodoResponse updateStatus(Long todoId, TodoStatusUpdateRequest request) {
        TodoItem todoItem = todoItemRepository.findById(todoId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TODO_NOT_FOUND));
        todoItem.updateStatus(request.status());
        return TodoResponse.from(todoItem);
    }

    @Transactional
    public void delete(Long todoId) {
        TodoItem todoItem = todoItemRepository.findById(todoId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TODO_NOT_FOUND));
        todoItemRepository.delete(todoItem);
    }

    public List<TodoResponse> getByProject(Long projectId) {
        return todoItemRepository.findAllByProjectIdOrderBySortOrder(projectId).stream()
                .map(TodoResponse::from)
                .toList();
    }

    @Transactional
    public void reorder(TodoReorderRequest request) {
        List<Long> todoIds = request.todoIds();
        for (int i = 0; i < todoIds.size(); i++) {
            TodoItem todoItem = todoItemRepository.findById(todoIds.get(i))
                    .orElseThrow(() -> new BusinessException(ErrorCode.TODO_NOT_FOUND));
            todoItem.updateSortOrder(i);
        }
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
