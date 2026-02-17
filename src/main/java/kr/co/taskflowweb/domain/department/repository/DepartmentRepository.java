package kr.co.taskflowweb.domain.department.repository;

import kr.co.taskflowweb.domain.department.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByIdAndDeletedFalse(Long id);

    List<Department> findAllByDeletedFalse();

    boolean existsByNameAndDeletedFalse(String name);
}
