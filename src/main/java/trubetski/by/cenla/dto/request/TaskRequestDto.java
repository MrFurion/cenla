package trubetski.by.cenla.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TaskRequestDto {


    @NotBlank(message = "Text is required")
    @Size(min = 3, message = "Text must contain at least 3 characters")
    @Pattern(
            regexp = ".*[a-zA-Zа-яА-ЯёЁ].*",
            message = "Text must contain at least one letter (not only numbers and special characters)"
    )
    private String originalText;
}
