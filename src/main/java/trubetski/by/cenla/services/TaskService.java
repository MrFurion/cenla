package trubetski.by.cenla.services;

import trubetski.by.cenla.dto.request.TaskRequestDto;
import trubetski.by.cenla.dto.response.TaskResponseDto;

import java.util.UUID;

/**
 * Service for managing text correction and spell-checking tasks.
 */
public interface TaskService {
    /**
     * Creates a new task for text correction.
     *
     * @param taskRequestDto request containing the original text and other parameters
     * @return the unique identifier (UUID) of the created task
     */
    UUID createTask(TaskRequestDto taskRequestDto);

    /**
     * Retrieves task details by its identifier.
     *
     * @param id the UUID of the task
     * @return DTO containing task information
     */
    TaskResponseDto findTaskById(UUID id);
}
