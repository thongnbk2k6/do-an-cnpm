package com.example.backend.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;




@Component
public class EmailSender{
    private final JavaMailSender mail;

    private final String fromEmail;



    public EmailSender(JavaMailSender mail, @Value("${app.mail.from}") String fromEmail) {
        this.mail = mail;
        this.fromEmail = fromEmail;
    }


    public void send(String to, String subject, String html) throws MessagingException {
        MimeMessage message = mail.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(html, true);
        mail.send(message);
    }
}