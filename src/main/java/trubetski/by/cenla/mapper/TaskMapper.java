package trubetski.by.cenla.mapper;


import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;
import trubetski.by.cenla.dto.request.TaskRequestDto;
import trubetski.by.cenla.dto.response.TaskResponseDto;
import trubetski.by.cenla.models.Task;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface TaskMapper {
    TaskMapper INSTANCE = Mappers.getMapper(TaskMapper.class);

    Task toTask(TaskRequestDto taskRequestDto);

    TaskResponseDto toTaskResponseDto(Task task);
}
