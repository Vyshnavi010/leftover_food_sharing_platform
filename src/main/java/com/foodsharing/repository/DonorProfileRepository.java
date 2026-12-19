package com.foodsharing.repository;

import com.foodsharing.entity.DonorProfile;
import com.foodsharing.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long> {
    Optional<DonorProfile> findByUser(User user);
    Optional<DonorProfile> findByUserId(Long userId);
    List<DonorProfile> findAllByOrderByTotalDonatedKgDesc();
}
