package com.example.backend.service;


import com.example.backend.entity.EmailOutbox;
import com.example.backend.entity.EmailStatus;
import com.example.backend.repository.EmailOutboxRepository;
import jakarta.mail.MessagingException;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;



@Component
public class EmailOutboxProcessor{

    private static final Logger log = LoggerFactory.getLogger(EmailOutboxProcessor.class);

    private final EmailOutboxRepository outbox;
    private final EmailRenderer renderer;
    private final EmailSender sender;
    private final int maxAttempts; // số lần gửi tối đa trước khi chuyển FAILED


    public EmailOutboxProcessor(EmailOutboxRepository outbox, EmailRenderer renderer, EmailSender sender,
                                @Value("${app.mail.max-attempts:3}") int maxAttempts) {
        this.outbox = outbox;
        this.renderer = renderer;
        this.sender = sender;
        this.maxAttempts = maxAttempts;
    }


    /** Mỗi email một transaction riêng; khoá dòng để không gửi trùng. */
    @Transactional
    public void process(UUID id){
        EmailOutbox email = outbox.findForUpdate(id).orElse(null);

        if(email == null || email.getStatus() != EmailStatus.PENDING) {
            log.debug("Email {} is not pending, skipping", id);
            return;
        }

        try{
            String html = renderer.render(email.getTemplate(), email.getPayload());
            sender.send(email.getToEmail(), email.getSubject(), html);
            email.markSent(Instant.now());
        } catch (MessagingException | RuntimeException ex) {
            log.warn("Send email {} failed (attempt {}): {}", id, email.getAttempts() + 1, ex.getMessage());
            email.markAttemptFailed(ex.getMessage(), maxAttempts, Instant.now());
        }
        // không cần save(): entity đang được quản lý trong transaction, Hibernate tự UPDATE khi commit
    }


}
