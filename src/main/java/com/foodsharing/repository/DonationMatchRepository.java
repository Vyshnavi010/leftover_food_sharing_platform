package com.foodsharing.repository;

import com.foodsharing.entity.DonationMatch;
import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.enums.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DonationMatchRepository extends JpaRepository<DonationMatch, Long> {
    List<DonationMatch> findByDonationOrderByRankOrderAsc(FoodDonation donation);
    List<DonationMatch> findByNgoOrderByCreatedAtDesc(NgoProfile ngo);
    List<DonationMatch> findByNgoAndMatchStatusInOrderByTotalScoreDesc(NgoProfile ngo, Collection<MatchStatus> statuses);
    Optional<DonationMatch> findByDonationAndNgo(FoodDonation donation, NgoProfile ngo);
    long countByNgoAndMatchStatus(NgoProfile ngo, MatchStatus status);
}
