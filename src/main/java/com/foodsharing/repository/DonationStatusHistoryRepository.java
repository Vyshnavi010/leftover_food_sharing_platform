package com.foodsharing.repository;

import com.foodsharing.entity.DonationStatusHistory;
import com.foodsharing.entity.FoodDonation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DonationStatusHistoryRepository extends JpaRepository<DonationStatusHistory, Long> {
    List<DonationStatusHistory> findByDonationOrderByCreatedAtAsc(FoodDonation donation);
    List<DonationStatusHistory> findByDonationIdOrderByCreatedAtAsc(Long donationId);
}
