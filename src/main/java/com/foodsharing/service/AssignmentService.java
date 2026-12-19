package com.foodsharing.service;

import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.PickupAssignment;
import com.foodsharing.entity.User;
import com.foodsharing.entity.VolunteerProfile;
import com.foodsharing.entity.enums.AssignmentStatus;
import com.foodsharing.entity.enums.AvailabilityStatus;
import com.foodsharing.entity.enums.DonationStatus;
import com.foodsharing.entity.enums.NotificationType;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.exception.ResourceNotFoundException;
import com.foodsharing.repository.FoodDonationRepository;
import com.foodsharing.repository.NgoProfileRepository;
import com.foodsharing.repository.PickupAssignmentRepository;
import com.foodsharing.repository.VolunteerProfileRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AssignmentService {

    private final PickupAssignmentRepository assignmentRepository;
    private final FoodDonationRepository donationRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final DonationService donationService;
    private final NotificationService notificationService;

    public AssignmentService(PickupAssignmentRepository assignmentRepository,
                             FoodDonationRepository donationRepository,
                             NgoProfileRepository ngoProfileRepository,
                             VolunteerProfileRepository volunteerProfileRepository,
                             DonationService donationService,
                             NotificationService notificationService) {
        this.assignmentRepository = assignmentRepository;
        this.donationRepository = donationRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.donationService = donationService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PickupAssignment assignVolunteer(Long donationId, Long volunteerId, User ngoUser, String pickupNotes) {
        NgoProfile ngo = ngoProfileRepository.findByUser(ngoUser)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found."));
        FoodDonation donation = donationRepository.findByIdForUpdate(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        if (donation.getAcceptedNgo() == null || !donation.getAcceptedNgo().getId().equals(ngo.getId())) {
            throw new AccessDeniedException("You can only assign volunteers to donations accepted by your NGO.");
        }
        if (donation.isPastDeadline()) {
            throw new BusinessException("Cannot assign a volunteer because the pickup deadline has passed.");
        }
        if (donation.getStatus() != DonationStatus.ACCEPTED && donation.getStatus() != DonationStatus.VOLUNTEER_ASSIGNED) {
            throw new BusinessException("Volunteer cannot be assigned when donation is in status: " + donation.getStatus().getDisplayName());
        }

        VolunteerProfile volunteer = volunteerProfileRepository.findById(volunteerId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer not found."));
        if (!volunteer.getUser().isActive()) {
            throw new BusinessException("Selected volunteer account is inactive.");
        }

        PickupAssignment assignment = assignmentRepository.findByDonation(donation).orElse(new PickupAssignment());
        assignment.setDonation(donation);
        assignment.setNgo(ngo);
        assignment.setVolunteer(volunteer);
        assignment.setAssignmentStatus(AssignmentStatus.ASSIGNED);
        assignment.setPickupNotes(pickupNotes != null && !pickupNotes.isBlank() ? pickupNotes.trim() : null);
        assignment.setRejectionReason(null);
        assignment.setAssignedAt(LocalDateTime.now());
        assignment = assignmentRepository.save(assignment);

        DonationStatus prev = donation.getStatus();
        donation.setStatus(DonationStatus.VOLUNTEER_ASSIGNED);
        donationRepository.save(donation);

        donationService.recordHistory(donation, prev, DonationStatus.VOLUNTEER_ASSIGNED, ngoUser,
                "Assigned volunteer " + volunteer.getUser().getFullName() + " (" + volunteer.getVehicleType().getDisplayName() + ").");

        notificationService.notifyUser(
                volunteer.getUser(),
                "New Pickup Assignment",
                ngo.getOrganizationName() + " assigned you to pick up '" + donation.getFoodName()
                        + "' (" + donation.getQuantityKg() + " kg) from " + donation.getPickupAddress() + ".",
                NotificationType.ASSIGNMENT,
                "ASSIGNMENT",
                assignment.getId(),
                "/volunteer/assignments"
        );
        notificationService.notifyUser(
                donation.getDonor().getUser(),
                "Volunteer Assigned",
                volunteer.getUser().getFullName() + " has been assigned to collect '" + donation.getFoodName() + "'.",
                NotificationType.STATUS,
                "DONATION",
                donation.getId(),
                "/donations/" + donation.getId() + "/track"
        );

        return assignment;
    }

    @Transactional
    public void volunteerRespond(Long assignmentId, User volunteerUser, boolean accept, String reason) {
        PickupAssignment pa = getAssignmentForVolunteer(assignmentId, volunteerUser);
        if (pa.getAssignmentStatus() != AssignmentStatus.ASSIGNED) {
            throw new BusinessException("This assignment can no longer be responded to.");
        }

        if (accept) {
            pa.setAssignmentStatus(AssignmentStatus.ACCEPTED);
            pa.setAcceptedAt(LocalDateTime.now());
            pa.getVolunteer().setAvailabilityStatus(AvailabilityStatus.BUSY);
            volunteerProfileRepository.save(pa.getVolunteer());
            assignmentRepository.save(pa);

            notificationService.notifyUser(
                    pa.getNgo().getUser(),
                    "Volunteer Accepted Pickup",
                    pa.getVolunteer().getUser().getFullName() + " accepted the pickup for '" + pa.getDonation().getFoodName() + "'.",
                    NotificationType.ASSIGNMENT,
                    "DONATION",
                    pa.getDonation().getId(),
                    "/ngo/dashboard"
            );
        } else {
            pa.setAssignmentStatus(AssignmentStatus.REJECTED);
            pa.setRejectionReason(reason != null && !reason.isBlank() ? reason.trim() : "Volunteer unavailable");
            assignmentRepository.save(pa);

            // Revert donation back to ACCEPTED so NGO can reassign another volunteer
            FoodDonation donation = pa.getDonation();
            DonationStatus prev = donation.getStatus();
            donation.setStatus(DonationStatus.ACCEPTED);
            donationRepository.save(donation);
            donationService.recordHistory(donation, prev, DonationStatus.ACCEPTED, volunteerUser,
                    "Volunteer " + volunteerUser.getFullName() + " declined pickup: " + pa.getRejectionReason() + ". Awaiting reassignment.");

            notificationService.notifyUser(
                    pa.getNgo().getUser(),
                    "Volunteer Declined Pickup — Reassign Needed",
                    volunteerUser.getFullName() + " declined pickup for '" + donation.getFoodName() + "'. Please assign another volunteer.",
                    NotificationType.ALERT,
                    "DONATION",
                    donation.getId(),
                    "/ngo/dashboard"
            );
        }
    }

    @Transactional
    public void updatePickupStatus(Long assignmentId, User volunteerUser, AssignmentStatus targetStatus, String notes) {
        PickupAssignment pa = getAssignmentForVolunteer(assignmentId, volunteerUser);
        FoodDonation donation = pa.getDonation();
        DonationStatus prevDonationStatus = donation.getStatus();

        if (targetStatus == AssignmentStatus.PICKED_UP) {
            if (pa.getAssignmentStatus() != AssignmentStatus.ACCEPTED && pa.getAssignmentStatus() != AssignmentStatus.ASSIGNED) {
                throw new BusinessException("Accept the assignment before confirming collection.");
            }
            pa.setAssignmentStatus(AssignmentStatus.PICKED_UP);
            if (pa.getAcceptedAt() == null) pa.setAcceptedAt(LocalDateTime.now());
            pa.setPickedUpAt(LocalDateTime.now());
            pa.getVolunteer().setAvailabilityStatus(AvailabilityStatus.BUSY);
            if (notes != null && !notes.isBlank()) pa.setPickupNotes(notes.trim());
            donation.setStatus(DonationStatus.PICKED_UP);

            donationService.recordHistory(donation, prevDonationStatus, DonationStatus.PICKED_UP, volunteerUser,
                    "Food collected from donor by " + volunteerUser.getFullName() + ". Physical inspection noted."
                            + (notes != null && !notes.isBlank() ? " Note: " + notes.trim() : ""));
            notifyParties(donation, "Food Collected",
                    "Volunteer " + volunteerUser.getFullName() + " collected '" + donation.getFoodName() + "'.");
        } else if (targetStatus == AssignmentStatus.IN_TRANSIT) {
            if (pa.getAssignmentStatus() != AssignmentStatus.PICKED_UP) {
                throw new BusinessException("Confirm food collection before marking In Transit.");
            }
            pa.setAssignmentStatus(AssignmentStatus.IN_TRANSIT);
            pa.setInTransitAt(LocalDateTime.now());
            donation.setStatus(DonationStatus.IN_TRANSIT);

            donationService.recordHistory(donation, prevDonationStatus, DonationStatus.IN_TRANSIT, volunteerUser,
                    "Food is in transit to " + pa.getNgo().getOrganizationName() + ".");
            notifyParties(donation, "Food In Transit",
                    "'" + donation.getFoodName() + "' is now in transit to " + pa.getNgo().getOrganizationName() + ".");
        } else if (targetStatus == AssignmentStatus.DELIVERED) {
            if (pa.getAssignmentStatus() != AssignmentStatus.PICKED_UP && pa.getAssignmentStatus() != AssignmentStatus.IN_TRANSIT) {
                throw new BusinessException("Food must be Picked Up or In Transit before marking Delivered.");
            }
            pa.setAssignmentStatus(AssignmentStatus.DELIVERED);
            pa.setDeliveredAt(LocalDateTime.now());
            if (notes != null && !notes.isBlank()) pa.setDeliveryNotes(notes.trim());
            donation.setStatus(DonationStatus.DELIVERED);

            // Free volunteer back to AVAILABLE
            pa.getVolunteer().setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
            volunteerProfileRepository.save(pa.getVolunteer());

            donationService.recordHistory(donation, prevDonationStatus, DonationStatus.DELIVERED, volunteerUser,
                    "Delivered to " + pa.getNgo().getOrganizationName() + ". Awaiting NGO final confirmation."
                            + (notes != null && !notes.isBlank() ? " Note: " + notes.trim() : ""));
            notificationService.notifyUser(
                    pa.getNgo().getUser(),
                    "Food Delivered — Confirm Receipt",
                    volunteerUser.getFullName() + " delivered '" + donation.getFoodName() + "'. Please inspect and confirm completion.",
                    NotificationType.STATUS,
                    "DONATION",
                    donation.getId(),
                    "/donations/" + donation.getId() + "/track"
            );
            notificationService.notifyUser(
                    donation.getDonor().getUser(),
                    "Food Delivered to NGO!",
                    "'" + donation.getFoodName() + "' reached " + pa.getNgo().getOrganizationName() + ".",
                    NotificationType.STATUS,
                    "DONATION",
                    donation.getId(),
                    "/donations/" + donation.getId() + "/track"
            );
        } else {
            throw new BusinessException("Unsupported pickup status transition.");
        }

        assignmentRepository.save(pa);
        donationRepository.save(donation);
    }

    /**
     * NGO confirms final delivery & receipt, transitioning status to COMPLETED and updating impact counters.
     */
    @Transactional
    public void confirmDeliveryByNgo(Long donationId, User ngoUser, String confirmationNotes) {
        NgoProfile ngo = ngoProfileRepository.findByUser(ngoUser)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found."));
        FoodDonation donation = donationRepository.findByIdForUpdate(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        if (donation.getAcceptedNgo() == null || !donation.getAcceptedNgo().getId().equals(ngo.getId())) {
            throw new AccessDeniedException("Only the accepting NGO can confirm delivery for this donation.");
        }
        if (donation.getStatus() != DonationStatus.DELIVERED
                && donation.getStatus() != DonationStatus.IN_TRANSIT
                && donation.getStatus() != DonationStatus.PICKED_UP) {
            throw new BusinessException("Cannot confirm delivery when donation is in status: " + donation.getStatus().getDisplayName());
        }

        DonationStatus prev = donation.getStatus();
        donation.setStatus(DonationStatus.COMPLETED);
        donationRepository.save(donation);

        // Update NGO total received
        ngo.setTotalReceivedKg(ngo.getTotalReceivedKg().add(donation.getQuantityKg()));
        ngoProfileRepository.save(ngo);

        assignmentRepository.findByDonation(donation).ifPresent(pa -> {
            if (pa.getDeliveredAt() == null) pa.setDeliveredAt(LocalDateTime.now());
            pa.setCompletedAt(LocalDateTime.now());
            pa.setAssignmentStatus(AssignmentStatus.COMPLETED);
            if (confirmationNotes != null && !confirmationNotes.isBlank()) {
                pa.setDeliveryNotes(confirmationNotes.trim());
            }
            VolunteerProfile vol = pa.getVolunteer();
            vol.setCompletedPickupsCount(vol.getCompletedPickupsCount() + 1);
            vol.setTotalRescuedKg(vol.getTotalRescuedKg().add(donation.getQuantityKg()));
            vol.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
            volunteerProfileRepository.save(vol);
            assignmentRepository.save(pa);

            notificationService.notifyUser(
                    vol.getUser(),
                    "Rescue Completed — Thank You!",
                    ngo.getOrganizationName() + " confirmed receipt of '" + donation.getFoodName() + "' (" + donation.getQuantityKg() + " kg).",
                    NotificationType.STATUS,
                    "DONATION",
                    donation.getId(),
                    "/volunteer/assignments"
            );
        });

        donationService.recordHistory(donation, prev, DonationStatus.COMPLETED, ngoUser,
                "Delivery confirmed & completed by " + ngo.getOrganizationName() + ". Approx. "
                        + donation.getEstimatedMeals() + " meals rescued."
                        + (confirmationNotes != null && !confirmationNotes.isBlank() ? " Note: " + confirmationNotes.trim() : ""));

        notificationService.notifyUser(
                donation.getDonor().getUser(),
                "Food Rescue Completed!",
                "Thank you! '" + donation.getFoodName() + "' (" + donation.getQuantityKg() + " kg, ~"
                        + donation.getEstimatedMeals() + " meals) has been safely received by " + ngo.getOrganizationName() + ".",
                NotificationType.STATUS,
                "DONATION",
                donation.getId(),
                "/donations/" + donation.getId() + "/track"
        );
    }

    private PickupAssignment getAssignmentForVolunteer(Long assignmentId, User volunteerUser) {
        PickupAssignment pa = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Pickup assignment not found."));
        if (!pa.getVolunteer().getUser().getId().equals(volunteerUser.getId())) {
            throw new AccessDeniedException("You are not authorized to modify this pickup assignment.");
        }
        return pa;
    }

    private void notifyParties(FoodDonation donation, String title, String msg) {
        notificationService.notifyUser(donation.getDonor().getUser(), title, msg,
                NotificationType.STATUS, "DONATION", donation.getId(), "/donations/" + donation.getId() + "/track");
        if (donation.getAcceptedNgo() != null) {
            notificationService.notifyUser(donation.getAcceptedNgo().getUser(), title, msg,
                    NotificationType.STATUS, "DONATION", donation.getId(), "/donations/" + donation.getId() + "/track");
        }
    }

    @Transactional(readOnly = true)
    public Optional<PickupAssignment> getByDonation(FoodDonation donation) {
        return assignmentRepository.findByDonation(donation);
    }

    @Transactional(readOnly = true)
    public List<PickupAssignment> getAssignmentsForVolunteer(VolunteerProfile volunteer) {
        return assignmentRepository.findByVolunteerOrderByAssignedAtDesc(volunteer);
    }

    @Transactional(readOnly = true)
    public List<PickupAssignment> getAssignmentsForNgo(NgoProfile ngo) {
        return assignmentRepository.findByNgoOrderByAssignedAtDesc(ngo);
    }

    @Transactional(readOnly = true)
    public List<PickupAssignment> getAllAssignments() {
        return assignmentRepository.findAllByOrderByAssignedAtDesc();
    }
}
