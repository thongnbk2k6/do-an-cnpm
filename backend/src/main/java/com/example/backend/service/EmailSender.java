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
        send(to, subject, html, null);
    }

    /**
     * listUnsubscribeUrl != null (email marketing): thêm header để Gmail / Yahoo hiện nút "Hủy đăng ký"
     * và hủy bằng 1 POST (RFC 8058). Yêu cầu bắt buộc với người gửi email hàng loạt.
     */
    public void send(String to, String subject, String html, String listUnsubscribeUrl) throws MessagingException {
        MimeMessage message = mail.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(html, true);
        if (listUnsubscribeUrl != null && !listUnsubscribeUrl.isBlank()) {
            message.setHeader("List-Unsubscribe", "<" + listUnsubscribeUrl + ">");
            message.setHeader("List-Unsubscribe-Post", "List-Unsubscribe=One-Click");
        }
        mail.send(message);
    }
}