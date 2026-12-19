package com.foodsharing.repository;

import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.User;
import com.foodsharing.entity.enums.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface NgoProfileRepository extends JpaRepository<NgoProfile, Long> {
    Optional<NgoProfile> findByUser(User user);
    Optional<NgoProfile> findByUserId(Long userId);
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
    List<NgoProfile> findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus status);
    List<NgoProfile> findAllByOrderByCreatedAtDesc();
    long countByVerificationStatus(VerificationStatus status);

    @Query("SELECT n FROM NgoProfile n WHERE n.verificationStatus = 'VERIFIED' AND n.acceptingDonations = true AND n.user.active = true")
    List<NgoProfile> findAllEligibleVerifiedNgos();
}
