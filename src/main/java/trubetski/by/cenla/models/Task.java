package trubetski.by.cenla.models;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;
import trubetski.by.cenla.enam.TaskStatus;

import java.util.UUID;

@Entity
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;
    private String originalText;
    private String correctedText;
    @Enumerated(EnumType.STRING)
    private TaskStatus status;
    private String language;
}
