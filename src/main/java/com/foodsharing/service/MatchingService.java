package com.foodsharing.service;

import com.foodsharing.entity.DonationMatch;
import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.enums.DonationStatus;
import com.foodsharing.entity.enums.FoodTypePreference;
import com.foodsharing.entity.enums.MatchStatus;
import com.foodsharing.entity.enums.NotificationType;
import com.foodsharing.repository.DonationMatchRepository;
import com.foodsharing.repository.FoodDonationRepository;
import com.foodsharing.repository.NgoProfileRepository;
import com.foodsharing.util.HaversineUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Smart Weighted Food Matching Algorithm:
 *   - Distance (Haversine):          30%
 *   - NGO food requirement & cap:    25%
 *   - Pickup urgency:                20%
 *   - NGO availability:              15%
 *   - Food type compatibility:       10%
 *
 * First filters out ineligible NGOs (verification status, active flag, accepting donations,
 * remaining capacity, food-type compatibility, pickup deadline, and service radius).
 */
@Service
public class MatchingService {

    private static final Logger log = LoggerFactory.getLogger(MatchingService.class);

    public static final double WEIGHT_DISTANCE = 0.30;
    public static final double WEIGHT_REQUIREMENT = 0.25;
    public static final double WEIGHT_URGENCY = 0.20;
    public static final double WEIGHT_AVAILABILITY = 0.15;
    public static final double WEIGHT_COMPATIBILITY = 0.10;

    private final NgoProfileRepository ngoProfileRepository;
    private final DonationMatchRepository matchRepository;
    private final FoodDonationRepository donationRepository;
    private final NotificationService notificationService;

    public MatchingService(NgoProfileRepository ngoProfileRepository,
                           DonationMatchRepository matchRepository,
                           FoodDonationRepository donationRepository,
                           NotificationService notificationService) {
        this.ngoProfileRepository = ngoProfileRepository;
        this.matchRepository = matchRepository;
        this.donationRepository = donationRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public List<DonationMatch> matchDonationToEligibleNgos(FoodDonation donation) {
        if (donation.isPastDeadline() || donation.getStatus().isTerminal()) {
            log.info("Skipping matching for donation #{} (status={}, deadline={})",
                    donation.getId(), donation.getStatus(), donation.getPickupDeadline());
            return List.of();
        }

        List<NgoProfile> candidateNgos = ngoProfileRepository.findAllEligibleVerifiedNgos();
        List<DonationMatch> existingMatches = matchRepository.findByDonationOrderByRankOrderAsc(donation);
        Set<Long> rejectedNgoIds = new HashSet<>();
        Map<Long, DonationMatch> existingByNgoId = new HashMap<>();
        for (DonationMatch m : existingMatches) {
            existingByNgoId.put(m.getNgo().getId(), m);
            if (m.getMatchStatus() == MatchStatus.REJECTED) {
                rejectedNgoIds.add(m.getNgo().getId());
            }
        }

        List<DonationMatch> scored = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (NgoProfile ngo : candidateNgos) {
            if (rejectedNgoIds.contains(ngo.getId())) {
                continue;
            }
            if (!isEligible(donation, ngo)) {
                continue;
            }

            double distanceKm = HaversineUtil.distanceKm(
                    donation.getLatitude().doubleValue(),
                    donation.getLongitude().doubleValue(),
                    ngo.getUser().getLatitude().doubleValue(),
                    ngo.getUser().getLongitude().doubleValue()
            );

            double radius = ngo.getServiceRadiusKm() != null && ngo.getServiceRadiusKm().doubleValue() > 0
                    ? ngo.getServiceRadiusKm().doubleValue() : 25.0;
            if (distanceKm > radius) {
                continue;
            }

            double distanceScore = calculateDistanceScore(distanceKm, radius);
            double requirementScore = calculateRequirementScore(donation, ngo);
            double urgencyScore = calculateUrgencyScore(donation, distanceKm, now);
            double availabilityScore = calculateAvailabilityScore(donation, ngo, now);
            double compatibilityScore = calculateCompatibilityScore(donation, ngo);

            double totalScore = distanceScore * WEIGHT_DISTANCE
                    + requirementScore * WEIGHT_REQUIREMENT
                    + urgencyScore * WEIGHT_URGENCY
                    + availabilityScore * WEIGHT_AVAILABILITY
                    + compatibilityScore * WEIGHT_COMPATIBILITY;

            totalScore = Math.max(0.0, Math.min(100.0, totalScore));

            DonationMatch match = existingByNgoId.getOrDefault(ngo.getId(), new DonationMatch());
            match.setDonation(donation);
            match.setNgo(ngo);
            match.setDistanceKm(scale2(distanceKm));
            match.setDistanceScore(scale2(distanceScore));
            match.setRequirementScore(scale2(requirementScore));
            match.setUrgencyScore(scale2(urgencyScore));
            match.setAvailabilityScore(scale2(availabilityScore));
            match.setCompatibilityScore(scale2(compatibilityScore));
            match.setTotalScore(scale2(totalScore));
            match.setMatchStatus(MatchStatus.RECOMMENDED);
            scored.add(match);
        }

        // Rank descending by totalScore, tie-break by shorter distance
        scored.sort(Comparator
                .comparing(DonationMatch::getTotalScore).reversed()
                .thenComparing(DonationMatch::getDistanceKm));

        int rank = 1;
        for (DonationMatch m : scored) {
            m.setRankOrder(rank);
            // Notify top 3 highest-scoring NGOs immediately
            if (rank <= 3) {
                m.setMatchStatus(MatchStatus.NOTIFIED);
            }
            rank++;
        }

        List<DonationMatch> saved = matchRepository.saveAll(scored);

        if (!saved.isEmpty()) {
            donation.setStatus(DonationStatus.MATCHED);
            donationRepository.save(donation);

            for (DonationMatch m : saved) {
                if (m.getMatchStatus() == MatchStatus.NOTIFIED) {
                    notificationService.notifyUser(
                            m.getNgo().getUser(),
                            "Smart Match Found (" + m.getTotalScore() + "/100)",
                            donation.getFoodName() + " (" + donation.getQuantityKg() + " kg, "
                                    + m.getDistanceKm() + " km away) matched your requirements. Inspect safety details before accepting.",
                            NotificationType.MATCH,
                            "DONATION",
                            donation.getId(),
                            "/ngo/matches"
                    );
                }
            }
        }

        return saved;
    }

    /**
     * When an NGO rejects a donation, promote the next eligible ranked NGO.
     * Returns the newly notified match if available.
     */
    @Transactional
    public Optional<DonationMatch> offerToNextEligibleNgo(FoodDonation donation) {
        List<DonationMatch> matches = matchRepository.findByDonationOrderByRankOrderAsc(donation);
        for (DonationMatch m : matches) {
            if (m.getMatchStatus() == MatchStatus.RECOMMENDED && isEligible(donation, m.getNgo())) {
                m.setMatchStatus(MatchStatus.NOTIFIED);
                matchRepository.save(m);

                notificationService.notifyUser(
                        m.getNgo().getUser(),
                        "New Food Rescue Offer (" + m.getTotalScore() + "/100)",
                        donation.getFoodName() + " (" + donation.getQuantityKg() + " kg, "
                                + m.getDistanceKm() + " km away) is now available for your NGO. Please review safety details.",
                        NotificationType.MATCH,
                        "DONATION",
                        donation.getId(),
                        "/ngo/matches"
                );
                return Optional.of(m);
            }
        }
        return Optional.empty();
    }

    public boolean isEligible(FoodDonation donation, NgoProfile ngo) {
        if (ngo == null || ngo.getUser() == null) return false;
        if (!ngo.getUser().isActive()) return false;
        if (ngo.getVerificationStatus() != com.foodsharing.entity.enums.VerificationStatus.VERIFIED) return false;
        if (!ngo.isAcceptingDonations()) return false;
        if (ngo.getUser().getLatitude() == null || ngo.getUser().getLongitude() == null) return false;
        if (donation.getLatitude() == null || donation.getLongitude() == null) return false;
        // Capacity filter
        if (ngo.getCurrentAvailableCapacityKg().compareTo(donation.getQuantityKg()) < 0) return false;
        // Food type compatibility filter
        if (!ngo.getPreferredFoodTypes().isCompatibleWith(donation.getFoodType())) return false;
        // Pickup deadline filter
        if (donation.getPickupDeadline().isBefore(LocalDateTime.now())) return false;
        return true;
    }

    /**
     * Distance score (0-100): linear decay from 100 at 0 km to 15 at max radius, giving strong preference to nearby NGOs.
     */
    private double calculateDistanceScore(double distanceKm, double maxRadiusKm) {
        if (distanceKm <= 0.5) return 100.0;
        double ratio = Math.min(1.0, distanceKm / Math.max(1.0, maxRadiusKm));
        return Math.max(10.0, 100.0 - (ratio * 85.0));
    }

    /**
     * NGO food requirement score (0-100): rewards preferred category match + good quantity fit relative to remaining capacity.
     */
    private double calculateRequirementScore(FoodDonation donation, NgoProfile ngo) {
        double categoryScore = ngo.prefersCategory(donation.getCategory()) ? 65.0 : 25.0;
        double availableCap = Math.max(1.0, ngo.getCurrentAvailableCapacityKg().doubleValue());
        double qty = donation.getQuantityKg().doubleValue();
        double utilization = qty / availableCap;
        // Sweet spot: fills 25%-90% of remaining capacity
        double fitScore;
        if (utilization >= 0.20 && utilization <= 0.85) {
            fitScore = 35.0;
        } else if (utilization < 0.20) {
            fitScore = 25.0;
        } else {
            fitScore = 30.0;
        }
        return Math.min(100.0, categoryScore + fitScore);
    }

    /**
     * Pickup urgency score (0-100): urgent donations (< 4 hrs remaining) prioritize closer NGOs that can rescue promptly.
     */
    private double calculateUrgencyScore(FoodDonation donation, double distanceKm, LocalDateTime now) {
        long minutesLeft = Math.max(0, Duration.between(now, donation.getPickupDeadline()).toMinutes());
        if (minutesLeft <= 120) {
            return distanceKm <= 5.0 ? 100.0 : (distanceKm <= 12.0 ? 78.0 : 45.0);
        } else if (minutesLeft <= 300) {
            return distanceKm <= 10.0 ? 92.0 : 70.0;
        } else if (minutesLeft <= 720) {
            return 80.0;
        }
        return 65.0;
    }

    /**
     * NGO availability score (0-100): remaining capacity ratio + currently within operating hours.
     */
    private double calculateAvailabilityScore(FoodDonation donation, NgoProfile ngo, LocalDateTime now) {
        double daily = Math.max(1.0, ngo.getDailyCapacityKg().doubleValue());
        double available = Math.max(0.0, ngo.getCurrentAvailableCapacityKg().doubleValue());
        double capRatioScore = Math.min(50.0, (available / daily) * 50.0);

        double hoursScore = isWithinOperatingHours(ngo, now.toLocalTime()) ? 50.0 : 20.0;
        return Math.min(100.0, capRatioScore + hoursScore);
    }

    /**
     * Food type compatibility score (0-100): exact preference match scores slightly higher than BOTH.
     */
    private double calculateCompatibilityScore(FoodDonation donation, NgoProfile ngo) {
        FoodTypePreference pref = ngo.getPreferredFoodTypes();
        if (pref.name().equals(donation.getFoodType().name())) {
            return 100.0;
        }
        if (pref == FoodTypePreference.BOTH) {
            return 88.0;
        }
        return 0.0;
    }

    private boolean isWithinOperatingHours(NgoProfile ngo, LocalTime time) {
        try {
            LocalTime start = LocalTime.parse(ngo.getOperatingHoursStart());
            LocalTime end = LocalTime.parse(ngo.getOperatingHoursEnd());
            if (end.isBefore(start)) {
                return !time.isBefore(start) || !time.isAfter(end);
            }
            return !time.isBefore(start) && !time.isAfter(end);
        } catch (Exception e) {
            return true;
        }
    }

    @Transactional(readOnly = true)
    public List<DonationMatch> getMatchesForDonation(FoodDonation donation) {
        return matchRepository.findByDonationOrderByRankOrderAsc(donation);
    }

    @Transactional(readOnly = true)
    public List<DonationMatch> getActiveMatchesForNgo(NgoProfile ngo) {
        return matchRepository.findByNgoAndMatchStatusInOrderByTotalScoreDesc(
                ngo, List.of(MatchStatus.NOTIFIED, MatchStatus.RECOMMENDED));
    }

    @Transactional(readOnly = true)
    public List<DonationMatch> getAllMatchesForNgo(NgoProfile ngo) {
        return matchRepository.findByNgoOrderByCreatedAtDesc(ngo);
    }

    private BigDecimal scale2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
