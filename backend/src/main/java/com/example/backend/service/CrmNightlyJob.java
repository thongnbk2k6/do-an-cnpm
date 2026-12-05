package com.example.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Mỗi đêm: giảm điểm quan tâm (×0.9) rồi tính lại giai đoạn vòng đời của mọi khách. */
@Component
public class CrmNightlyJob {
    private static final Logger log = LoggerFactory.getLogger(CrmNightlyJob.class);
    private final InterestService interests;
    private final CrmProfileService profiles;

    public CrmNightlyJob(InterestService interests, CrmProfileService profiles) {
        this.interests = interests;
        this.profiles = profiles;
    }

    @Scheduled(cron = "${app.crm.nightly-cron:0 0 2 * * *}", zone = "${app.crm.zone:Asia/Ho_Chi_Minh}")
    public void run() {
        try {
            int removed = interests.decayAll();
            int refreshed = profiles.refreshAll();
            log.info("CRM nightly: decayed interest (removed {} tiny rows), refreshed {} profiles", removed, refreshed);
        } catch (RuntimeException ex) {
            log.error("CRM nightly job failed", ex);
        }
    }
}
