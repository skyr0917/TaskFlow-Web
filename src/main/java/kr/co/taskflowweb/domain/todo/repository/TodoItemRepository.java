package kr.co.taskflowweb.domain.todo.repository;

import kr.co.taskflowweb.domain.todo.entity.TodoItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TodoItemRepository extends JpaRepository<TodoItem, Long> {

    List<TodoItem> findAllByUserIdAndProjectIdOrderBySortOrder(Long userId, Long projectId);

    List<TodoItem> findAllByProjectIdOrderBySortOrder(Long projectId);
}
