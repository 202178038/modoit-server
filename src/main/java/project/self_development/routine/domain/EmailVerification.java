package project.self_development.routine.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EmailVerification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int pid;
    @Column(unique = true, nullable = false)
    private String email;
    private int authNum;
    private LocalDateTime createdAt; // 인증번호를 보낸 시각
    private int failCount;           // 틀린 횟수
}
