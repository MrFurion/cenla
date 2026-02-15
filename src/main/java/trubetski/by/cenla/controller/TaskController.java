package trubetski.by.cenla.controller;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import trubetski.by.cenla.dto.request.TaskRequestDto;
import trubetski.by.cenla.dto.response.TaskResponseDto;
import trubetski.by.cenla.services.TaskService;

import java.util.UUID;

@RestController
@RequestMapping("/task")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService taskService;


    @GetMapping("/{uuid}")
    @Operation(summary = "Get task by ID", description = "Returns task details or 404 if not found")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Task found"),
            @ApiResponse(responseCode = "404", description = "Task not found"),
            @ApiResponse(responseCode = "400", description = "Invalid UUID format")
    })
    public ResponseEntity<TaskResponseDto> findTaskById(@PathVariable UUID uuid) {
        TaskResponseDto taskResponseDto = taskService.findTaskById(uuid);
        return ResponseEntity.ok(taskResponseDto);
    }


    @PostMapping
    @Operation(summary = "Create new task", description = "Creates a text correction task and returns its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Task created"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<UUID> createTask(@Validated @RequestBody TaskRequestDto taskRequestDto) {
        UUID uuid = taskService.createTask(taskRequestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(uuid);
    }
}
