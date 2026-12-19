package com.foodsharing.scheduler;

import com.foodsharing.service.DonationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DonationExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(DonationExpirationScheduler.class);

    private final DonationService donationService;

    public DonationExpirationScheduler(DonationService donationService) {
        this.donationService = donationService;
    }

    @Scheduled(fixedRateString = "${app.scheduler.expiration-interval-ms:60000}", initialDelay = 30000)
    public void checkAndExpireDonations() {
        int expiredCount = donationService.expireOverdueDonations();
        if (expiredCount > 0) {
            log.info("Scheduled expiration task marked {} donation(s) as EXPIRED.", expiredCount);
        }
    }
}
