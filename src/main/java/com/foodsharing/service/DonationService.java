package com.foodsharing.service;

import com.foodsharing.dto.DonationFormDto;
import com.foodsharing.entity.*;
import com.foodsharing.entity.enums.*;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.exception.ResourceNotFoundException;
import com.foodsharing.repository.*;
import com.foodsharing.util.FileUploadUtil;
import com.foodsharing.util.ImpactCalculatorUtil;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DonationService {

    private final FoodDonationRepository donationRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final DonationMatchRepository matchRepository;
    private final PickupAssignmentRepository assignmentRepository;
    private final DonationStatusHistoryRepository historyRepository;
    private final MatchingService matchingService;
    private final NotificationService notificationService;
    private final FileUploadUtil fileUploadUtil;
    private final ImpactCalculatorUtil impactCalculator;

    public DonationService(FoodDonationRepository donationRepository,
                           DonorProfileRepository donorProfileRepository,
                           NgoProfileRepository ngoProfileRepository,
                           DonationMatchRepository matchRepository,
                           PickupAssignmentRepository assignmentRepository,
                           DonationStatusHistoryRepository historyRepository,
                           MatchingService matchingService,
                           NotificationService notificationService,
                           FileUploadUtil fileUploadUtil,
                           ImpactCalculatorUtil impactCalculator) {
        this.donationRepository = donationRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.matchRepository = matchRepository;
        this.assignmentRepository = assignmentRepository;
        this.historyRepository = historyRepository;
        this.matchingService = matchingService;
        this.notificationService = notificationService;
        this.fileUploadUtil = fileUploadUtil;
        this.impactCalculator = impactCalculator;
    }

    @Transactional
    public FoodDonation createDonation(User donorUser, DonationFormDto dto, MultipartFile imageFile) {
        DonorProfile donor = donorProfileRepository.findByUser(donorUser)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found."));

        validateDonationTimes(dto.getPreparedAt(), dto.getPickupDeadline());

        String imagePath = null;
        if (imageFile != null && !imageFile.isEmpty()) {
            imagePath = fileUploadUtil.saveFoodImage(imageFile);
        }

        FoodDonation donation = new FoodDonation();
        donation.setDonor(donor);
        donation.setFoodName(dto.getFoodName().trim());
        donation.setDescription(trimToNull(dto.getDescription()));
        donation.setCategory(dto.getCategory());
        donation.setFoodType(dto.getFoodType());
        donation.setQuantityKg(dto.getQuantityKg());
        donation.setEstimatedMeals(impactCalculator.estimateMeals(dto.getQuantityKg()));
        donation.setImagePath(imagePath);
        donation.setPreparedAt(dto.getPreparedAt());
        donation.setPickupDeadline(dto.getPickupDeadline());
        donation.setStorageCondition(dto.getStorageCondition());
        donation.setHandlingInstructions(trimToNull(dto.getHandlingInstructions()));
        donation.setAllergenInfo(dto.getAllergenInfo().trim());
        donation.setSafetyDeclaredByDonor(dto.isSafetyDeclaredByDonor());
        donation.setPickupAddress(dto.getPickupAddress().trim());
        donation.setCity(dto.getCity().trim());
        donation.setLatitude(dto.getLatitude());
        donation.setLongitude(dto.getLongitude());
        donation.setStatus(DonationStatus.POSTED);

        donation = donationRepository.save(donation);
        recordHistory(donation, null, DonationStatus.POSTED, donorUser,
                "Donation posted by donor with handling & allergen disclosures. Manual safety verification required at pickup.");

        // Step: Move to UNDER_VALIDATION
        DonationStatus prev = donation.getStatus();
        donation.setStatus(DonationStatus.UNDER_VALIDATION);
        donation = donationRepository.save(donation);
        recordHistory(donation, prev, DonationStatus.UNDER_VALIDATION, null,
                "System validated preparation time, pickup deadline, storage condition, and allergen metadata. Food safety is NOT auto-certified by time or image.");

        // Update donor count
        donor.setTotalDonationsCount(donor.getTotalDonationsCount() + 1);
        donor.setTotalDonatedKg(donor.getTotalDonatedKg().add(donation.getQuantityKg()));
        donorProfileRepository.save(donor);

        // Run Smart Matching Algorithm
        List<DonationMatch> matches = matchingService.matchDonationToEligibleNgos(donation);
        if (!matches.isEmpty()) {
            recordHistory(donation, DonationStatus.UNDER_VALIDATION, DonationStatus.MATCHED, null,
                    "Smart matching ranked " + matches.size() + " eligible verified NGO(s). Top match: "
                            + matches.get(0).getNgo().getOrganizationName()
                            + " (Score: " + matches.get(0).getTotalScore() + "/100, Distance: "
                            + matches.get(0).getDistanceKm() + " km).");

            notificationService.notifyUser(
                    donorUser,
                    "Donation Matched with Nearby NGOs",
                    "Your donation '" + donation.getFoodName() + "' matched with " + matches.size()
                            + " verified NGO(s). Top match: " + matches.get(0).getNgo().getOrganizationName() + ".",
                    NotificationType.MATCH,
                    "DONATION",
                    donation.getId(),
                    "/donations/" + donation.getId() + "/track"
            );
        } else {
            notificationService.notifyUser(
                    donorUser,
                    "Donation Posted — Searching for NGOs",
                    "Your donation '" + donation.getFoodName() + "' is live, but no eligible NGO within range matched yet. It remains visible to verified NGOs.",
                    NotificationType.INFO,
                    "DONATION",
                    donation.getId(),
                    "/donations/" + donation.getId() + "/track"
            );
        }

        return donation;
    }

    private void validateDonationTimes(LocalDateTime preparedAt, LocalDateTime pickupDeadline) {
        LocalDateTime now = LocalDateTime.now();
        if (preparedAt.isAfter(now.plusMinutes(15))) {
            throw new BusinessException("Preparation time cannot be in the future.");
        }
        if (pickupDeadline.isBefore(now.plusMinutes(15))) {
            throw new BusinessException("Pickup deadline must be at least 15 minutes from now.");
        }
        if (!pickupDeadline.isAfter(preparedAt)) {
            throw new BusinessException("Pickup deadline must be after the preparation time.");
        }
        if (preparedAt.isBefore(now.minusHours(72))) {
            throw new BusinessException("Food prepared more than 72 hours ago cannot be listed for safety reasons.");
        }
    }

    /**
     * Prevents race conditions and double-acceptance using pessimistic write lock + optimistic @Version.
     */
    @Transactional
    public FoodDonation acceptDonationByNgo(Long donationId, User ngoUser, String safetyAckNotes) {
        NgoProfile ngo = ngoProfileRepository.findByUser(ngoUser)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found."));

        if (ngo.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BusinessException("Your NGO must be verified by an administrator before accepting donations.");
        }

        FoodDonation donation = donationRepository.findByIdForUpdate(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("Food donation not found."));

        if (donation.isPastDeadline()) {
            expireSingleDonation(donation);
            throw new BusinessException("This donation has already expired and cannot be accepted.");
        }
        if (donation.getAcceptedNgo() != null) {
            throw new BusinessException("This donation has already been accepted by another NGO.");
        }
        if (donation.getStatus() != DonationStatus.MATCHED
                && donation.getStatus() != DonationStatus.UNDER_VALIDATION
                && donation.getStatus() != DonationStatus.POSTED) {
            throw new BusinessException("This donation is no longer available (current status: "
                    + donation.getStatus().getDisplayName() + ").");
        }
        if (!ngo.getPreferredFoodTypes().isCompatibleWith(donation.getFoodType())) {
            throw new BusinessException("This donation food type (" + donation.getFoodType().getDisplayName()
                    + ") is not compatible with your NGO preference.");
        }
        if (ngo.getCurrentAvailableCapacityKg().compareTo(donation.getQuantityKg()) < 0) {
            throw new BusinessException("Insufficient available capacity (" + ngo.getCurrentAvailableCapacityKg()
                    + " kg available, " + donation.getQuantityKg() + " kg required).");
        }

        DonationStatus prevStatus = donation.getStatus();
        donation.setAcceptedNgo(ngo);
        donation.setStatus(DonationStatus.ACCEPTED);
        donation = donationRepository.save(donation);

        // Reserve capacity
        BigDecimal remaining = ngo.getCurrentAvailableCapacityKg().subtract(donation.getQuantityKg());
        ngo.setCurrentAvailableCapacityKg(remaining.max(BigDecimal.ZERO));
        ngoProfileRepository.save(ngo);

        // Update all match rows: winning NGO -> ACCEPTED, others -> CANCELLED
        List<DonationMatch> allMatches = matchRepository.findByDonationOrderByRankOrderAsc(donation);
        boolean ngoHadMatch = false;
        for (DonationMatch m : allMatches) {
            if (m.getNgo().getId().equals(ngo.getId())) {
                m.setMatchStatus(MatchStatus.ACCEPTED);
                m.setResponseNotes(trimToNull(safetyAckNotes));
                m.setRespondedAt(LocalDateTime.now());
                ngoHadMatch = true;
            } else if (m.getMatchStatus() == MatchStatus.NOTIFIED || m.getMatchStatus() == MatchStatus.RECOMMENDED) {
                m.setMatchStatus(MatchStatus.CANCELLED);
                m.setResponseNotes("Accepted by another eligible NGO.");
                m.setRespondedAt(LocalDateTime.now());
            }
        }
        matchRepository.saveAll(allMatches);

        if (!ngoHadMatch) {
            // Direct claim from Available Donations list — record a match row for traceability
            DonationMatch direct = new DonationMatch();
            direct.setDonation(donation);
            direct.setNgo(ngo);
            direct.setDistanceKm(BigDecimal.ZERO);
            direct.setDistanceScore(BigDecimal.valueOf(100));
            direct.setRequirementScore(BigDecimal.valueOf(100));
            direct.setUrgencyScore(BigDecimal.valueOf(100));
            direct.setAvailabilityScore(BigDecimal.valueOf(100));
            direct.setCompatibilityScore(BigDecimal.valueOf(100));
            direct.setTotalScore(BigDecimal.valueOf(100));
            direct.setRankOrder(1);
            direct.setMatchStatus(MatchStatus.ACCEPTED);
            direct.setResponseNotes("Accepted directly from available feed. " + (safetyAckNotes != null ? safetyAckNotes : ""));
            direct.setRespondedAt(LocalDateTime.now());
            matchRepository.save(direct);
        }

        recordHistory(donation, prevStatus, DonationStatus.ACCEPTED, ngoUser,
                "Accepted by " + ngo.getOrganizationName() + ". Pending physical safety inspection & volunteer pickup."
                        + (safetyAckNotes != null && !safetyAckNotes.isBlank() ? " Note: " + safetyAckNotes.trim() : ""));

        notificationService.notifyUser(
                donation.getDonor().getUser(),
                "Donation Accepted!",
                ngo.getOrganizationName() + " accepted '" + donation.getFoodName() + "'. They will assign a volunteer shortly.",
                NotificationType.STATUS,
                "DONATION",
                donation.getId(),
                "/donations/" + donation.getId() + "/track"
        );
        return donation;
    }

    /**
     * NGO rejects a donation (including safety concerns). Automatically falls back to the next eligible NGO.
     */
    @Transactional
    public void rejectDonationByNgo(Long donationId, User ngoUser, String reason, boolean safetyConcern) {
        NgoProfile ngo = ngoProfileRepository.findByUser(ngoUser)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found."));
        FoodDonation donation = donationRepository.findByIdForUpdate(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        String fullReason = (safetyConcern ? "[SAFETY CONCERN] " : "") + (reason == null || reason.isBlank() ? "Rejected by NGO" : reason.trim());

        Optional<DonationMatch> matchOpt = matchRepository.findByDonationAndNgo(donation, ngo);
        if (matchOpt.isPresent()) {
            DonationMatch match = matchOpt.get();
            match.setMatchStatus(MatchStatus.REJECTED);
            match.setResponseNotes(fullReason);
            match.setRespondedAt(LocalDateTime.now());
            matchRepository.save(match);
        }

        // If this NGO had accepted it previously, release capacity and revert to matching
        if (donation.getAcceptedNgo() != null && donation.getAcceptedNgo().getId().equals(ngo.getId())) {
            DonationStatus prev = donation.getStatus();
            ngo.setCurrentAvailableCapacityKg(
                    ngo.getCurrentAvailableCapacityKg().add(donation.getQuantityKg()).min(ngo.getDailyCapacityKg()));
            ngoProfileRepository.save(ngo);
            donation.setAcceptedNgo(null);

            if (safetyConcern) {
                donation.setStatus(DonationStatus.REJECTED);
                donation.setRejectionReason(fullReason);
                donationRepository.save(donation);
                recordHistory(donation, prev, DonationStatus.REJECTED, ngoUser,
                        "Rejected by " + ngo.getOrganizationName() + " due to safety concern: " + fullReason);
                notificationService.notifyUser(
                        donation.getDonor().getUser(),
                        "Donation Rejected — Safety Concern",
                        ngo.getOrganizationName() + " flagged a safety concern on '" + donation.getFoodName() + "': " + reason,
                        NotificationType.SAFETY,
                        "DONATION",
                        donation.getId(),
                        "/donations/" + donation.getId() + "/track"
                );
                notificationService.notifyAdmins(
                        "Safety Rejection Flagged",
                        ngo.getOrganizationName() + " rejected donation #" + donation.getId() + " (" + donation.getFoodName() + ") for safety reasons.",
                        NotificationType.SAFETY,
                        "DONATION",
                        donation.getId(),
                        "/admin/donations"
                );
                return;
            } else {
                donation.setStatus(DonationStatus.MATCHED);
                donationRepository.save(donation);
            }
        }

        // If safety concern raised during offer stage, log alert for admin and block unsafe redistribution
        if (safetyConcern) {
            recordHistory(donation, donation.getStatus(), donation.getStatus(), ngoUser,
                    ngo.getOrganizationName() + " declined match citing safety concern: " + fullReason);
            notificationService.notifyAdmins(
                    "Safety Concern Reported on Donation #" + donation.getId(),
                    ngo.getOrganizationName() + " reported: " + fullReason,
                    NotificationType.SAFETY,
                    "DONATION",
                    donation.getId(),
                    "/admin/donations"
            );
        }

        // Fallback to the next eligible NGO in the ranked queue
        Optional<DonationMatch> nextMatch = matchingService.offerToNextEligibleNgo(donation);
        if (nextMatch.isPresent()) {
            recordHistory(donation, donation.getStatus(), DonationStatus.MATCHED, null,
                    "Automatically offered to next eligible NGO: " + nextMatch.get().getNgo().getOrganizationName()
                            + " (Score: " + nextMatch.get().getTotalScore() + "/100).");
            notificationService.notifyUser(
                    donation.getDonor().getUser(),
                    "Offered to Next Eligible NGO",
                    ngo.getOrganizationName() + " declined '" + donation.getFoodName()
                            + "'. We automatically offered it to " + nextMatch.get().getNgo().getOrganizationName() + ".",
                    NotificationType.INFO,
                    "DONATION",
                    donation.getId(),
                    "/donations/" + donation.getId() + "/track"
            );
        } else {
            // Check if any active match still exists
            boolean anyOpen = matchRepository.findByDonationOrderByRankOrderAsc(donation).stream()
                    .anyMatch(m -> m.getMatchStatus() == MatchStatus.NOTIFIED || m.getMatchStatus() == MatchStatus.RECOMMENDED);
            if (!anyOpen && donation.getAcceptedNgo() == null) {
                DonationStatus prev = donation.getStatus();
                donation.setStatus(DonationStatus.REJECTED);
                donation.setRejectionReason(fullReason + " (No remaining eligible NGOs available)");
                donationRepository.save(donation);
                recordHistory(donation, prev, DonationStatus.REJECTED, ngoUser,
                        "All matched NGOs declined this donation. Last reason: " + fullReason);
                notificationService.notifyUser(
                        donation.getDonor().getUser(),
                        "Donation Could Not Be Placed",
                        "No remaining eligible NGOs could accept '" + donation.getFoodName() + "'.",
                        NotificationType.ALERT,
                        "DONATION",
                        donation.getId(),
                        "/donations/" + donation.getId() + "/track"
                );
            }
        }
    }

    @Transactional
    public void cancelDonation(Long donationId, User user, String reason) {
        FoodDonation donation = donationRepository.findByIdForUpdate(donationId)
                .orElseThrow(() -> new ResourceNotFoundException("Donation not found."));

        boolean isAdmin = user.getRole() == Role.ADMIN;
        boolean isOwner = donation.getDonor().getUser().getId().equals(user.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You cannot cancel another user's donation.");
        }
        if (donation.getStatus().isTerminal()
                || donation.getStatus() == DonationStatus.PICKED_UP
                || donation.getStatus() == DonationStatus.IN_TRANSIT
                || donation.getStatus() == DonationStatus.DELIVERED) {
            throw new BusinessException("Cannot cancel a donation in status: " + donation.getStatus().getDisplayName());
        }

        DonationStatus prev = donation.getStatus();
        donation.setStatus(DonationStatus.CANCELLED);
        donation.setCancellationReason(trimToNull(reason));
        donationRepository.save(donation);

        if (donation.getAcceptedNgo() != null) {
            NgoProfile ngo = donation.getAcceptedNgo();
            ngo.setCurrentAvailableCapacityKg(
                    ngo.getCurrentAvailableCapacityKg().add(donation.getQuantityKg()).min(ngo.getDailyCapacityKg()));
            ngoProfileRepository.save(ngo);
            notificationService.notifyUser(
                    ngo.getUser(),
                    "Donation Cancelled",
                    "'" + donation.getFoodName() + "' was cancelled. Reason: " + (reason != null ? reason : "N/A"),
                    NotificationType.ALERT,
                    "DONATION",
                    donation.getId(),
                    "/ngo/dashboard"
            );
        }

        assignmentRepository.findByDonation(donation).ifPresent(pa -> {
            pa.setAssignmentStatus(AssignmentStatus.CANCELLED);
            assignmentRepository.save(pa);
            notificationService.notifyUser(
                    pa.getVolunteer().getUser(),
                    "Pickup Assignment Cancelled",
                    "Pickup for '" + donation.getFoodName() + "' has been cancelled.",
                    NotificationType.ALERT,
                    "ASSIGNMENT",
                    pa.getId(),
                    "/volunteer/assignments"
            );
        });

        List<DonationMatch> matches = matchRepository.findByDonationOrderByRankOrderAsc(donation);
        for (DonationMatch m : matches) {
            if (m.getMatchStatus() == MatchStatus.NOTIFIED || m.getMatchStatus() == MatchStatus.RECOMMENDED) {
                m.setMatchStatus(MatchStatus.CANCELLED);
            }
        }
        matchRepository.saveAll(matches);

        recordHistory(donation, prev, DonationStatus.CANCELLED, user,
                "Donation cancelled" + (reason != null && !reason.isBlank() ? ": " + reason.trim() : "."));
    }

    @Transactional
    public int expireOverdueDonations() {
        List<FoodDonation> overdue = donationRepository.findExpirablePastDeadline(
                DonationStatus.expirableStatuses(), LocalDateTime.now());
        int count = 0;
        for (FoodDonation d : overdue) {
            expireSingleDonation(d);
            count++;
        }
        return count;
    }

    @Transactional
    public void expireSingleDonation(FoodDonation donation) {
        if (!donation.getStatus().isExpirable()) {
            return;
        }
        DonationStatus prev = donation.getStatus();
        donation.setStatus(DonationStatus.EXPIRED);
        donationRepository.save(donation);

        if (donation.getAcceptedNgo() != null) {
            NgoProfile ngo = donation.getAcceptedNgo();
            ngo.setCurrentAvailableCapacityKg(
                    ngo.getCurrentAvailableCapacityKg().add(donation.getQuantityKg()).min(ngo.getDailyCapacityKg()));
            ngoProfileRepository.save(ngo);
        }

        List<DonationMatch> matches = matchRepository.findByDonationOrderByRankOrderAsc(donation);
        for (DonationMatch m : matches) {
            if (m.getMatchStatus() == MatchStatus.NOTIFIED || m.getMatchStatus() == MatchStatus.RECOMMENDED) {
                m.setMatchStatus(MatchStatus.EXPIRED);
            }
        }
        matchRepository.saveAll(matches);

        assignmentRepository.findByDonation(donation).ifPresent(pa -> {
            if (pa.getAssignmentStatus() == AssignmentStatus.ASSIGNED || pa.getAssignmentStatus() == AssignmentStatus.ACCEPTED) {
                pa.setAssignmentStatus(AssignmentStatus.CANCELLED);
                assignmentRepository.save(pa);
                if (pa.getVolunteer().getAvailabilityStatus() == AvailabilityStatus.BUSY) {
                    pa.getVolunteer().setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
                }
            }
        });

        recordHistory(donation, prev, DonationStatus.EXPIRED, null,
                "Automatically marked EXPIRED because pickup deadline (" + donation.getPickupDeadline() + ") passed. Blocked from distribution for food safety.");

        notificationService.notifyUser(
                donation.getDonor().getUser(),
                "Donation Expired",
                "'" + donation.getFoodName() + "' passed its pickup deadline and was automatically marked Expired for food safety.",
                NotificationType.SAFETY,
                "DONATION",
                donation.getId(),
                "/donations/" + donation.getId() + "/track"
        );
    }

    @Transactional
    public void recordHistory(FoodDonation donation, DonationStatus from, DonationStatus to, User actor, String notes) {
        DonationStatusHistory history = new DonationStatusHistory();
        history.setDonation(donation);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setChangedByUser(actor);
        history.setChangedByRole(actor != null ? actor.getRole().name() : "SYSTEM");
        history.setNotes(notes);
        historyRepository.save(history);
    }

    @Transactional(readOnly = true)
    public FoodDonation getById(Long id) {
        return donationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food donation not found."));
    }

    @Transactional(readOnly = true)
    public List<FoodDonation> getDonationsByDonor(DonorProfile donor) {
        return donationRepository.findByDonorOrderByCreatedAtDesc(donor);
    }

    @Transactional(readOnly = true)
    public List<FoodDonation> getDonationsByNgo(NgoProfile ngo) {
        return donationRepository.findByAcceptedNgoOrderByUpdatedAtDesc(ngo);
    }

    @Transactional(readOnly = true)
    public List<FoodDonation> getAvailableDonationsForNgo(NgoProfile ngo, String category, String foodType, String city, String query) {
        List<FoodDonation> list = donationRepository.findByStatusInOrderByPickupDeadlineAsc(
                List.of(DonationStatus.POSTED, DonationStatus.UNDER_VALIDATION, DonationStatus.MATCHED));
        return list.stream()
                .filter(d -> !d.isPastDeadline())
                .filter(d -> d.getAcceptedNgo() == null)
                .filter(d -> category == null || category.isBlank() || d.getCategory().name().equalsIgnoreCase(category))
                .filter(d -> foodType == null || foodType.isBlank() || d.getFoodType().name().equalsIgnoreCase(foodType))
                .filter(d -> city == null || city.isBlank() || d.getCity().toLowerCase().contains(city.toLowerCase()))
                .filter(d -> query == null || query.isBlank()
                        || d.getFoodName().toLowerCase().contains(query.toLowerCase())
                        || d.getPickupAddress().toLowerCase().contains(query.toLowerCase()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FoodDonation> searchDonations(DonationStatus status, FoodCategory category, FoodType foodType, String city, String query) {
        return donationRepository.searchDonations(
                status,
                category,
                foodType,
                trimToNull(city),
                trimToNull(query)
        );
    }

    @Transactional(readOnly = true)
    public List<DonationStatusHistory> getHistory(FoodDonation donation) {
        return historyRepository.findByDonationOrderByCreatedAtAsc(donation);
    }

    @Transactional(readOnly = true)
    public boolean canUserViewDonation(User user, FoodDonation donation) {
        if (user.getRole() == Role.ADMIN) return true;
        if (user.getRole() == Role.DONOR) {
            return donation.getDonor().getUser().getId().equals(user.getId());
        }
        if (user.getRole() == Role.NGO) {
            if (donation.getAcceptedNgo() != null && donation.getAcceptedNgo().getUser().getId().equals(user.getId())) {
                return true;
            }
            if (donation.getStatus() == DonationStatus.MATCHED
                    || donation.getStatus() == DonationStatus.UNDER_VALIDATION
                    || donation.getStatus() == DonationStatus.POSTED) {
                return true;
            }
            return matchRepository.findByDonationAndNgo(donation,
                    ngoProfileRepository.findByUser(user).orElse(null)).isPresent();
        }
        if (user.getRole() == Role.VOLUNTEER) {
            return assignmentRepository.findByDonation(donation)
                    .map(a -> a.getVolunteer().getUser().getId().equals(user.getId()))
                    .orElse(false);
        }
        return false;
    }

    private String trimToNull(String val) {
        return (val == null || val.trim().isEmpty()) ? null : val.trim();
    }
}
