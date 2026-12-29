package project.self_development.routine.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import project.self_development.routine.domain.EmailVerification;
import project.self_development.routine.domain.User;
import project.self_development.routine.dto.PasswordResetRequestDto;
import project.self_development.routine.repository.EmailRepository;
import project.self_development.routine.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordResetTest {
    private static final String EMAIL = "user@example.com";
    private static final int CODE = 123456;

    private final EmailRepository emailRepository = mock(EmailRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private UserService userService;
    private User user;
    private EmailVerification verification;

    @BeforeEach
    void setUp() {
        MailService mailService = new MailService(emailRepository, mock(JavaMailSender.class));
        userService = new UserService(userRepository, passwordEncoder, mock(AuthenticationManager.class), mailService);

        user = new User();
        user.setEmail(EMAIL);
        user.setPassword(passwordEncoder.encode("old-password"));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        verification = EmailVerification.builder()
                .email(EMAIL).authNum(CODE).createdAt(LocalDateTime.now()).build();
        when(emailRepository.findByEmail(EMAIL)).thenReturn(Optional.of(verification));
        when(emailRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(verification));
    }

    @Test
    @DisplayName("인증번호가 맞으면 비밀번호를 바꾸고 인증번호를 지운다")
    void resetWithValidCode() {
        userService.ResetPassword(request(CODE));

        assertTrue(passwordEncoder.matches("new-password", user.getPassword()));
        verify(emailRepository).delete(verification);
    }

    @Test
    @DisplayName("인증번호를 요청한 적이 없으면 거절한다")
    void rejectWithoutCode() {
        when(emailRepository.findByEmailForUpdate(EMAIL)).thenReturn(Optional.empty());

        assertRejected(CODE);
    }

    @Test
    @DisplayName("인증번호가 틀리면 거절하고, 다섯 번 틀리면 맞는 번호도 거절한다")
    void rejectAfterFiveFailures() {
        for (int i = 0; i < 5; i++) {
            assertRejected(CODE + 1);
        }
        assertRejected(CODE);
    }

    @Test
    @DisplayName("보낸 지 5분이 지난 인증번호는 거절한다")
    void rejectExpiredCode() {
        verification.setCreatedAt(LocalDateTime.now().minusMinutes(6));

        assertRejected(CODE);
    }

    private void assertRejected(int code) {
        assertThrows(IllegalArgumentException.class, () -> userService.ResetPassword(request(code)));
        assertTrue(passwordEncoder.matches("old-password", user.getPassword()));
    }

    private PasswordResetRequestDto request(int code) {
        PasswordResetRequestDto dto = new PasswordResetRequestDto();
        dto.setEmail(EMAIL);
        dto.setAuthNum(code);
        dto.setPassword("new-password");
        return dto;
    }
}
