package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Override
    public void sendVerificationEmail(String toEmail, String firstName, String verificationCode) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            // properties dosyasındaki mailinle burası eşleşmese de Spring Boot properties'i baz alır
            helper.setFrom("iklimehatunkurt@gmail.com");
            helper.setTo(toEmail);
            helper.setSubject("Bakım Yönetim Sistemi Doğrulama Kodu");


            String htmlBody = "<html><head></head><body>" +
                    "<h2>Sayın " + firstName + "</h2>" +
                    "<br><br>" +
                    "<h2>Doğrulama Kodunuz : " + verificationCode + "</h2>" +
                    "</body></html>";

            helper.setText(htmlBody, true);

            mailSender.send(message);
            log.info("{} adresine doğrulama kodu başarıyla gönderildi.", toEmail);

        } catch (MessagingException e) {
            log.error("Mail gönderimi sırasında bir hata oluştu: {}", e.getMessage());
        }
    }
}