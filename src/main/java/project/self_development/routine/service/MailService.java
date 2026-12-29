package project.self_development.routine.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import project.self_development.routine.domain.EmailVerification;
import project.self_development.routine.repository.EmailRepository;

import java.io.UnsupportedEncodingException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MailService {
    private final EmailRepository repository;
    private final JavaMailSender javaMailSender;
    @Value("${spring.mail.username}")
    private String senderEmail;
    private static final SecureRandom random = new SecureRandom();
    private static final int EXPIRE_MINUTES = 5; // 인증번호 유효 시간
    private static final int MAX_FAIL_COUNT = 5; // 틀릴 수 있는 횟수

    private int createNumber(){
        return random.nextInt(900000) + 100000; // 100000 ~ 999999
    }
    @Transactional
    public MimeMessage CreateMail(String mail){
        int number = createNumber();
        MimeMessage message = javaMailSender.createMimeMessage();

        try{
            message.setFrom(new InternetAddress(senderEmail, "자기계발 루틴 앱", "UTF-8"));
            message.setRecipients(MimeMessage.RecipientType.TO, mail);
            message.setSubject("자기계발 루틴 앱 이메일 인증");
            String body = "";
            body += "<h3>" + "요청하신 인증 번호입니다." + "</h3>";
            body += "<h1>" + number + "</h1>";
            body += "<h3>" + "감사합니다." + "</h3>";
            message.setText(body, "UTF-8", "html");

            Optional<EmailVerification> verification = repository.findByEmail(mail);
            if(verification.isPresent()){
                EmailVerification emailVerification = verification.get();
                emailVerification.setAuthNum(number);
                emailVerification.setCreatedAt(LocalDateTime.now());
                emailVerification.setFailCount(0);
                repository.save(emailVerification);
            }
            else{
                EmailVerification entity = new EmailVerification();
                entity.setEmail(mail);
                entity.setAuthNum(number);
                entity.setCreatedAt(LocalDateTime.now());
                repository.save(entity);
            }
        } catch (MessagingException e){
            if (mail == null || mail.trim().isEmpty()) {
                throw new IllegalArgumentException("이메일 주소가 유효하지 않습니다: " + mail);
            }
            e.printStackTrace();
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        return message;
    }
    public void sendMail(String mail) {
        MimeMessage message = CreateMail(mail);
        javaMailSender.send(message);
    }

    // 인증번호가 맞는지 확인. 유효 시간이 지났거나 여러 번 틀렸으면 맞는 번호도 거절한다
    @Transactional
    public boolean verifyCode(String mail, int authNum) {
        EmailVerification verification = repository.findByEmailForUpdate(mail).orElse(null);
        if (verification == null || isExpired(verification) || verification.getFailCount() >= MAX_FAIL_COUNT) {
            return false;
        }
        if (verification.getAuthNum() != authNum) {
            verification.setFailCount(verification.getFailCount() + 1);
            return false;
        }
        return true;
    }

    private boolean isExpired(EmailVerification verification) {
        LocalDateTime createdAt = verification.getCreatedAt();
        return createdAt == null || createdAt.plusMinutes(EXPIRE_MINUTES).isBefore(LocalDateTime.now());
    }

    // 사용한 인증번호는 다시 쓸 수 없게 삭제
    public void removeCode(String mail) {
        repository.findByEmail(mail).ifPresent(repository::delete);
    }
}
