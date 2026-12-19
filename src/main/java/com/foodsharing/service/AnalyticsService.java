package com.foodsharing.service;

import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.enums.*;
import com.foodsharing.repository.*;
import com.foodsharing.util.ImpactCalculatorUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AnalyticsService {

    private final UserRepository userRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final FoodDonationRepository donationRepository;
    private final ComplaintRepository complaintRepository;
    private final ImpactCalculatorUtil impactCalculator;

    public AnalyticsService(UserRepository userRepository,
                            NgoProfileRepository ngoProfileRepository,
                            VolunteerProfileRepository volunteerProfileRepository,
                            FoodDonationRepository donationRepository,
                            ComplaintRepository complaintRepository,
                            ImpactCalculatorUtil impactCalculator) {
        this.userRepository = userRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.donationRepository = donationRepository;
        this.complaintRepository = complaintRepository;
        this.impactCalculator = impactCalculator;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPublicPlatformStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        BigDecimal rescuedKg = safeBigDecimal(donationRepository.sumRescuedKg());
        long meals = safeLong(donationRepository.sumRescuedMeals());
        stats.put("totalDonors", userRepository.countByRole(Role.DONOR));
        stats.put("verifiedNgos", ngoProfileRepository.countByVerificationStatus(VerificationStatus.VERIFIED));
        stats.put("totalVolunteers", userRepository.countByRole(Role.VOLUNTEER));
        stats.put("totalDonations", donationRepository.count());
        stats.put("rescuedKg", rescuedKg.setScale(1, RoundingMode.HALF_UP));
        stats.put("estimatedMeals", meals);
        stats.put("co2SavedKg", impactCalculator.estimateCo2SavedKg(rescuedKg));
        return stats;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAdminAnalytics() {
        Map<String, Object> data = new LinkedHashMap<>();
        BigDecimal rescuedKg = safeBigDecimal(donationRepository.sumRescuedKg());
        long rescuedMeals = safeLong(donationRepository.sumRescuedMeals());

        data.put("totalDonors", userRepository.countByRole(Role.DONOR));
        data.put("verifiedNgos", ngoProfileRepository.countByVerificationStatus(VerificationStatus.VERIFIED));
        data.put("pendingNgos", ngoProfileRepository.countByVerificationStatus(VerificationStatus.PENDING));
        data.put("totalVolunteers", userRepository.countByRole(Role.VOLUNTEER));
        data.put("availableVolunteers", volunteerProfileRepository.countByAvailabilityStatus(AvailabilityStatus.AVAILABLE));
        data.put("totalDonations", donationRepository.count());
        data.put("rescuedKg", rescuedKg.setScale(1, RoundingMode.HALF_UP));
        data.put("successfulDeliveries", donationRepository.countByStatus(DonationStatus.COMPLETED)
                + donationRepository.countByStatus(DonationStatus.DELIVERED));
        data.put("expiredDonations", donationRepository.countByStatus(DonationStatus.EXPIRED));
        data.put("cancelledDonations", donationRepository.countByStatus(DonationStatus.CANCELLED));
        data.put("estimatedMeals", rescuedMeals);
        data.put("openComplaints", complaintRepository.countByStatusIn(List.of(ComplaintStatus.OPEN, ComplaintStatus.IN_REVIEW)));
        data.put("co2SavedKg", impactCalculator.estimateCo2SavedKg(rescuedKg));
        data.put("waterSavedLiters", impactCalculator.estimateWaterSavedLiters(rescuedKg));

        // Chart datasets from all donations
        List<FoodDonation> all = donationRepository.findAllByOrderByCreatedAtDesc();

        // Monthly trends (last 6 months)
        Map<YearMonth, BigDecimal> monthlyKg = new LinkedHashMap<>();
        Map<YearMonth, Long> monthlyCount = new LinkedHashMap<>();
        YearMonth current = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            monthlyKg.put(ym, BigDecimal.ZERO);
            monthlyCount.put(ym, 0L);
        }
        for (FoodDonation d : all) {
            YearMonth ym = YearMonth.from(d.getCreatedAt());
            if (monthlyKg.containsKey(ym)) {
                monthlyCount.put(ym, monthlyCount.get(ym) + 1);
                if (d.getStatus() == DonationStatus.COMPLETED || d.getStatus() == DonationStatus.DELIVERED) {
                    monthlyKg.put(ym, monthlyKg.get(ym).add(d.getQuantityKg()));
                }
            }
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        List<String> monthLabels = new ArrayList<>();
        List<Double> monthKgValues = new ArrayList<>();
        List<Long> monthCountValues = new ArrayList<>();
        for (YearMonth ym : monthlyKg.keySet()) {
            monthLabels.add(ym.format(fmt));
            monthKgValues.add(monthlyKg.get(ym).setScale(1, RoundingMode.HALF_UP).doubleValue());
            monthCountValues.add(monthlyCount.get(ym));
        }
        data.put("monthLabels", monthLabels);
        data.put("monthKgValues", monthKgValues);
        data.put("monthCountValues", monthCountValues);

        // Category distribution
        Map<String, Long> categoryMap = new LinkedHashMap<>();
        for (FoodCategory c : FoodCategory.values()) {
            categoryMap.put(c.getDisplayName(), 0L);
        }
        for (FoodDonation d : all) {
            String key = d.getCategory().getDisplayName();
            categoryMap.put(key, categoryMap.getOrDefault(key, 0L) + 1);
        }
        data.put("categoryLabels", new ArrayList<>(categoryMap.keySet()));
        data.put("categoryValues", new ArrayList<>(categoryMap.values()));

        // Status distribution
        Map<String, Long> statusMap = new LinkedHashMap<>();
        for (DonationStatus s : DonationStatus.values()) {
            long c = all.stream().filter(d -> d.getStatus() == s).count();
            if (c > 0) {
                statusMap.put(s.getDisplayName(), c);
            }
        }
        data.put("statusLabels", new ArrayList<>(statusMap.keySet()));
        data.put("statusValues", new ArrayList<>(statusMap.values()));

        return data;
    }

    @Transactional(readOnly = true)
    public List<FoodDonation> getMonthlyDonations(int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);
        return donationRepository.findByCreatedAtBetween(start, end);
    }

    @Transactional(readOnly = true)
    public String generateDonationsCsv(Integer year, Integer month) {
        List<FoodDonation> donations;
        if (year != null && month != null) {
            donations = getMonthlyDonations(year, month);
        } else {
            donations = donationRepository.findAllByOrderByCreatedAtDesc();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("ID,Food Name,Category,Type,Quantity (kg),Est. Meals,CO2 Saved (kg),Status,City,Donor,NGO,Prepared At,Pickup Deadline,Created At\n");
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        for (FoodDonation d : donations) {
            sb.append(d.getId()).append(',')
              .append(csvEscape(d.getFoodName())).append(',')
              .append(csvEscape(d.getCategory().getDisplayName())).append(',')
              .append(csvEscape(d.getFoodType().getDisplayName())).append(',')
              .append(d.getQuantityKg()).append(',')
              .append(d.getEstimatedMeals()).append(',')
              .append(impactCalculator.estimateCo2SavedKg(d.getQuantityKg())).append(',')
              .append(csvEscape(d.getStatus().getDisplayName())).append(',')
              .append(csvEscape(d.getCity())).append(',')
              .append(csvEscape(d.getDonor().getDisplayName())).append(',')
              .append(csvEscape(d.getAcceptedNgo() != null ? d.getAcceptedNgo().getOrganizationName() : "Unassigned")).append(',')
              .append(d.getPreparedAt() != null ? d.getPreparedAt().format(dtf) : "").append(',')
              .append(d.getPickupDeadline() != null ? d.getPickupDeadline().format(dtf) : "").append(',')
              .append(d.getCreatedAt() != null ? d.getCreatedAt().format(dtf) : "")
              .append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCurrentMonthReport() {
        LocalDate now = LocalDate.now();
        List<FoodDonation> monthly = getMonthlyDonations(now.getYear(), now.getMonthValue());
        BigDecimal totalKg = BigDecimal.ZERO;
        BigDecimal rescuedKg = BigDecimal.ZERO;
        int completedCount = 0;
        int expiredCount = 0;
        int meals = 0;

        for (FoodDonation d : monthly) {
            totalKg = totalKg.add(d.getQuantityKg());
            if (d.getStatus() == DonationStatus.COMPLETED || d.getStatus() == DonationStatus.DELIVERED) {
                rescuedKg = rescuedKg.add(d.getQuantityKg());
                completedCount++;
                meals += d.getEstimatedMeals();
            } else if (d.getStatus() == DonationStatus.EXPIRED) {
                expiredCount++;
            }
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("monthName", now.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        report.put("totalCount", monthly.size());
        report.put("completedCount", completedCount);
        report.put("expiredCount", expiredCount);
        report.put("totalKg", totalKg.setScale(1, RoundingMode.HALF_UP));
        report.put("rescuedKg", rescuedKg.setScale(1, RoundingMode.HALF_UP));
        report.put("estimatedMeals", meals);
        report.put("co2SavedKg", impactCalculator.estimateCo2SavedKg(rescuedKg));
        report.put("waterSavedLiters", impactCalculator.estimateWaterSavedLiters(rescuedKg));
        return report;
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private BigDecimal safeBigDecimal(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private long safeLong(Long val) {
        return val != null ? val : 0L;
    }
}
