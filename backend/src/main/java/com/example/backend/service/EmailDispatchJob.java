package com.example.backend.service;


import com.example.backend.entity.EmailStatus;
import com.example.backend.repository.EmailOutboxRepository;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;



@Component
public class EmailDispatchJob{

    private static final Logger log = LoggerFactory.getLogger(EmailDispatchJob.class);

    private final EmailOutboxRepository outbox;
    private final EmailOutboxProcessor processor;
    private final int batchSize; //batch size for processing emails


    public EmailDispatchJob(EmailOutboxRepository outbox, EmailOutboxProcessor processor, @Value("${app.mail.batch-size:50}") int batchSize) {
        this.outbox = outbox;
        this.processor = processor;
        this.batchSize = batchSize;
    }


    @Scheduled(initialDelayString = "PT20S", fixedDelayString = "PT30S")
    public void dispatch(){
        for (UUID id: outbox.findDueIds(EmailStatus.PENDING, Instant.now(),
        PageRequest.of(0, batchSize))){

            try{
                processor.process(id);


            }catch (RuntimeException e){
                log.warn("Failed to process email {}", id, e);
            }

        }
           
    }



}