package trubetski.by.cenla.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import trubetski.by.cenla.enam.TaskStatus;
import trubetski.by.cenla.models.Task;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    Optional<Task> findById(UUID id);

    @Query("SELECT t FROM Task t WHERE t.status = :status")
    List<Task> findTaskByStatus(TaskStatus status);
}
