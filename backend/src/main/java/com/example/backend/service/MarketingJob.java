package com.example.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 9h sáng mỗi ngày: quét giỏ hàng bỏ quên + lead nóng, tạo chiến dịch chờ staff duyệt (KHÔNG gửi). */
@Component
public class MarketingJob {
    private static final Logger log = LoggerFactory.getLogger(MarketingJob.class);
    private final CampaignService campaigns;

    public MarketingJob(CampaignService campaigns) {
        this.campaigns = campaigns;
    }

    @Scheduled(cron = "${app.marketing.scan-cron:0 0 9 * * *}", zone = "${app.crm.zone:Asia/Ho_Chi_Minh}")
    public void run() {
        try {
            int pending = campaigns.generate().size();
            log.info("Marketing scan: {} campaign(s) waiting for staff approval", pending);
        } catch (RuntimeException ex) {
            log.error("Marketing scan failed", ex);
        }
    }
}
