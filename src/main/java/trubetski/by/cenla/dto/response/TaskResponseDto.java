package trubetski.by.cenla.dto.response;

import lombok.Data;
import trubetski.by.cenla.enam.TaskStatus;

@Data
public class TaskResponseDto {
    private String correctedText;
    private TaskStatus status;
}
