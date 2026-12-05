package com.example.backend.service;


import com.example.backend.entity.EmailOutbox;
import com.example.backend.repository.EmailOutboxRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;


@Service 
public class EmailOutboxService{

    private final EmailOutboxRepository outbox;
    private final JsonMapper jsonMapper;


    public EmailOutboxService(EmailOutboxRepository outbox, JsonMapper jsonMapper) {
        this.outbox = outbox;
        this.jsonMapper = jsonMapper;
    }


    @Transactional
    public Optional<UUID> enqueue(UUID customerID,
        String toEmail, String kind, String template,
        String subject, Map<String, Object> payload,
        String dedupeKey, Instant scheduledAt) {

            if(dedupeKey != null && outbox.existsByDedupeKey(dedupeKey)) {
                return Optional.empty();
            }

            String json  = jsonMapper.writeValueAsString(payload == null ? Map.of() :  payload); 

            EmailOutbox email  = new EmailOutbox(customerID, toEmail, kind, template, subject, json, dedupeKey, scheduledAt, Instant.now());


            return Optional.of(outbox.save(email).getId());

    }


}