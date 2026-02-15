package trubetski.by.cenla.repositories;


import org.junit.jupiter.api.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit4.SpringRunner;
import trubetski.by.cenla.models.Task;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RunWith(SpringRunner.class)
@DataJpaTest
@ActiveProfiles("testcontainers")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Sql(scripts = {"classpath:db/data.sql"})
public class TaskRepositoryTest {
    @Autowired
    private TaskRepository taskRepository;

    @Test
    void findById_shouldReturnTask_whenExists() {
        UUID existingId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

        Optional<Task> taskOpt = taskRepository.findById(existingId);

        assertTrue(taskOpt.isPresent());
        assertEquals(existingId, taskOpt.get().getId());
    }
}
