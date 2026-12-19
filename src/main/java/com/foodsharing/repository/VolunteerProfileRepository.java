package com.foodsharing.repository;

import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.User;
import com.foodsharing.entity.VolunteerProfile;
import com.foodsharing.entity.enums.AvailabilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VolunteerProfileRepository extends JpaRepository<VolunteerProfile, Long> {
    Optional<VolunteerProfile> findByUser(User user);
    Optional<VolunteerProfile> findByUserId(Long userId);
    List<VolunteerProfile> findByAvailabilityStatusAndUserActiveTrueOrderByCompletedPickupsCountAsc(AvailabilityStatus status);
    List<VolunteerProfile> findByAssignedNgoAndAvailabilityStatusAndUserActiveTrue(NgoProfile ngo, AvailabilityStatus status);
    List<VolunteerProfile> findAllByOrderByCompletedPickupsCountDesc();
    long countByAvailabilityStatus(AvailabilityStatus status);
}
