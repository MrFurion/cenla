package trubetski.by.cenla.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import trubetski.by.cenla.dto.request.TaskRequestDto;
import trubetski.by.cenla.dto.response.TaskResponseDto;
import trubetski.by.cenla.enam.TaskStatus;
import trubetski.by.cenla.exception.IllegalLanguageException;
import trubetski.by.cenla.exception.TaskNotFoundException;
import trubetski.by.cenla.models.Task;
import trubetski.by.cenla.repositories.TaskRepository;
import trubetski.by.cenla.services.impl.TaskServiceImpl;
import trubetski.by.cenla.services.impl.YandexSpellerService;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {
    @Mock
    private TaskRepository taskRepository;

    @Mock
    private YandexSpellerService yandexSpellerService;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Captor
    private ArgumentCaptor<Task> taskCaptor;

    private UUID taskId;
    private Task task;

    @BeforeEach
    void setUp() {
        taskId = UUID.randomUUID();
        task = Task.builder()
                .id(taskId)
                .originalText("привет как дела")
                .language("ru")
                .status(TaskStatus.NEW)
                .build();
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void createTask_shouldSaveTaskWithCorrectLanguageAndNewStatus() {
        LocaleContextHolder.setLocale(new Locale("ru"));

        TaskRequestDto dto = new TaskRequestDto();
        dto.setOriginalText("привет как дела");

        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task t = invocation.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });

        UUID createdId = taskService.createTask(dto);

        verify(taskRepository).save(taskCaptor.capture());

        Task captured = taskCaptor.getValue();
        assertThat(captured.getLanguage()).isEqualTo("ru");
        assertThat(captured.getStatus()).isEqualTo(TaskStatus.NEW);
        assertThat(captured.getOriginalText()).isEqualTo("привет как дела");
        assertThat(createdId).isNotNull();
    }

    @Test
    void createTask_unsupportedLanguage_shouldThrow() {
        LocaleContextHolder.setLocale(new Locale("fr"));

        TaskRequestDto dto = new TaskRequestDto();
        dto.setOriginalText("bonjour");

        assertThatThrownBy(() -> taskService.createTask(dto))
                .isInstanceOf(IllegalLanguageException.class);
    }


    @Test
    void findTaskById_existingTask_shouldReturnDto() {
        UUID taskId = UUID.randomUUID();

        Task task = Task.builder()
                .id(taskId)
                .originalText("привет как дела")
                .correctedText("Привет, как дела?")
                .language("ru")
                .status(TaskStatus.DONE)
                .build();

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        TaskResponseDto result = taskService.findTaskById(taskId);

        assertThat(result).isNotNull();
        assertThat(result.getCorrectedText()).isEqualTo("Привет, как дела?");
        assertThat(result.getStatus()).isEqualTo(TaskStatus.DONE);
        verify(taskRepository).findById(taskId);
        verifyNoMoreInteractions(taskRepository);
    }

    @Test
    void findTaskById_notFound_shouldThrowTaskNotFoundException() {
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.findTaskById(taskId))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void changeStatus_shouldUpdateTaskStatus() {
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenReturn(task);

        taskService.changeStatus(taskId, TaskStatus.PROCESSING);

        verify(taskRepository).save(taskCaptor.capture());
        assertThat(taskCaptor.getValue().getStatus()).isEqualTo(TaskStatus.PROCESSING);
    }

    @Test
    void startProcessing_shouldMoveNewTasksToProcessing() {
        Task t1 = Task.builder().id(UUID.randomUUID()).status(TaskStatus.NEW).build();
        Task t2 = Task.builder().id(UUID.randomUUID()).status(TaskStatus.NEW).build();

        when(taskRepository.findTaskByStatus(TaskStatus.NEW))
                .thenReturn(List.of(t1, t2));

        when(taskRepository.findById(t1.getId())).thenReturn(Optional.of(t1));
        when(taskRepository.findById(t2.getId())).thenReturn(Optional.of(t2));

        taskService.startProcessing();

        verify(taskRepository, times(2)).findById(any(UUID.class));
        verify(taskRepository, times(2)).save(taskCaptor.capture());

        List<Task> captured = taskCaptor.getAllValues();
        assertThat(captured)
                .hasSize(2)
                .extracting(Task::getStatus)
                .containsOnly(TaskStatus.PROCESSING);
    }

    @Test
    void processTasks_success_shouldSetDoneAndCorrectedText() {
        task.setStatus(TaskStatus.PROCESSING);
        when(taskRepository.findTaskByStatus(TaskStatus.PROCESSING))
                .thenReturn(List.of(task));

        when(yandexSpellerService.correctText("привет как дела", "ru"))
                .thenReturn("Привет, как дела?");

        taskService.processTasks();

        verify(yandexSpellerService).correctText("привет как дела", "ru");
        verify(taskRepository).save(taskCaptor.capture());

        Task saved = taskCaptor.getValue();
        assertThat(saved.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(saved.getCorrectedText()).isEqualTo("Привет, как дела?");
    }

    @Test
    void processTasks_yandexError_shouldSetErrorStatusAndThrow() {
        task.setStatus(TaskStatus.PROCESSING);

        when(taskRepository.findTaskByStatus(TaskStatus.PROCESSING))
                .thenReturn(List.of(task));

        when(taskRepository.findById(task.getId()))
                .thenReturn(Optional.of(task));

        when(yandexSpellerService.correctText(anyString(), anyString()))
                .thenThrow(new RuntimeException("Yandex timeout"));

        assertThatThrownBy(() -> taskService.processTasks())
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.INTERNAL_SERVER_ERROR);

        verify(taskRepository).save(taskCaptor.capture());
        assertThat(taskCaptor.getValue().getStatus()).isEqualTo(TaskStatus.ERROR);

        verify(taskRepository, times(1)).save(any(Task.class));
    }
}
