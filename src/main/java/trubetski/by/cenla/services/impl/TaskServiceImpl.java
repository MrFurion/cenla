package trubetski.by.cenla.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import trubetski.by.cenla.dto.request.TaskRequestDto;
import trubetski.by.cenla.dto.response.TaskResponseDto;
import trubetski.by.cenla.enam.TaskStatus;
import trubetski.by.cenla.exception.TaskNotFoundException;
import trubetski.by.cenla.mapper.TaskMapper;
import trubetski.by.cenla.models.Task;
import trubetski.by.cenla.repositories.TaskRepository;
import trubetski.by.cenla.services.TaskService;
import trubetski.by.cenla.util.ValidateLanguage;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {
    private final TaskRepository taskRepository;
    private final YandexSpellerService yandexSpellerService;

    @Transactional
    public UUID createTask(TaskRequestDto taskRequestDto) {
        Task task = TaskMapper.INSTANCE.toTask(taskRequestDto);
        String lang = LocaleContextHolder.getLocale().getLanguage().toLowerCase();
        ValidateLanguage.validateLanguage(lang);
        task.setLanguage(lang);
        task.setStatus(TaskStatus.NEW);
        taskRepository.save(task);
        return task.getId();
    }

    public TaskResponseDto findTaskById(UUID id) {
        Task task = taskRepository.findById(id).orElseThrow(TaskNotFoundException::new);
        return TaskMapper.INSTANCE.toTaskResponseDto(task);
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void startProcessing() {
        List<Task> newTasks = taskRepository.findTaskByStatus(TaskStatus.NEW);
        for (Task task : newTasks) {
            changeStatus(task.getId(), TaskStatus.PROCESSING);
        }
        processTasks();
    }

    @Transactional
    public void changeStatus(UUID id, TaskStatus newStatus) {
        Task task = taskRepository.findById(id).orElseThrow(TaskNotFoundException::new);
        task.setStatus(newStatus);
        taskRepository.save(task);
    }

    @Transactional
    public void processTasks() {
        List<Task> newTasks = taskRepository.findTaskByStatus(TaskStatus.PROCESSING);
        for (Task task : newTasks) {
            try {
                String corrected = yandexSpellerService.correctText(task.getOriginalText(), task.getLanguage());
                task.setCorrectedText(corrected);
                task.setStatus(TaskStatus.DONE);
                log.info("Task {} processed successfully", task.getId());
            } catch (Exception ex) {
                changeStatus(task.getId(), TaskStatus.ERROR);
                log.error("Error processing task {}: {}", task.getId(), ex.getMessage(), ex);
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
            }
            taskRepository.save(task);
        }
    }
}
