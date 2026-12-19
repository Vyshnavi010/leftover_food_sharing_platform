package com.foodsharing.repository;

import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.PickupAssignment;
import com.foodsharing.entity.VolunteerProfile;
import com.foodsharing.entity.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PickupAssignmentRepository extends JpaRepository<PickupAssignment, Long> {
    Optional<PickupAssignment> findByDonation(FoodDonation donation);
    Optional<PickupAssignment> findByDonationId(Long donationId);
    List<PickupAssignment> findByVolunteerOrderByAssignedAtDesc(VolunteerProfile volunteer);
    List<PickupAssignment> findByVolunteerAndAssignmentStatusInOrderByAssignedAtDesc(VolunteerProfile volunteer, Collection<AssignmentStatus> statuses);
    List<PickupAssignment> findByNgoOrderByAssignedAtDesc(NgoProfile ngo);
    List<PickupAssignment> findAllByOrderByAssignedAtDesc();
    long countByVolunteerAndAssignmentStatusIn(VolunteerProfile volunteer, Collection<AssignmentStatus> statuses);
    long countByAssignmentStatusIn(Collection<AssignmentStatus> statuses);
}
