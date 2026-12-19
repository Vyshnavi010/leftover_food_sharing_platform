package com.foodsharing;

import com.foodsharing.dto.DonationFormDto;
import com.foodsharing.dto.RegisterDto;
import com.foodsharing.entity.*;
import com.foodsharing.entity.enums.*;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.repository.FoodDonationRepository;
import com.foodsharing.repository.NgoProfileRepository;
import com.foodsharing.repository.UserRepository;
import com.foodsharing.repository.VolunteerProfileRepository;
import com.foodsharing.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FoodSharingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserService userService;
    @Autowired private DonationService donationService;
    @Autowired private MatchingService matchingService;
    @Autowired private AssignmentService assignmentService;
    @Autowired private AnalyticsService analyticsService;
    @Autowired private UserRepository userRepository;
    @Autowired private NgoProfileRepository ngoProfileRepository;
    @Autowired private VolunteerProfileRepository volunteerProfileRepository;
    @Autowired private FoodDonationRepository donationRepository;

    @Test
    void seedDataLoadedCorrectly() {
        assertEquals(1, userRepository.countByRole(Role.ADMIN));
        assertEquals(5, userRepository.countByRole(Role.DONOR));
        assertEquals(5, userRepository.countByRole(Role.NGO));
        assertEquals(5, userRepository.countByRole(Role.VOLUNTEER));
        assertEquals(20, donationRepository.count());
    }

    @Test
    void publicPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/about")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void roleBasedLoginRedirectionWorks() throws Exception {
        mockMvc.perform(formLogin("/login").user("email", "admin@foodshare.local").password("Admin@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        mockMvc.perform(formLogin("/login").user("email", "donor1@foodshare.local").password("Donor@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donor/dashboard"));

        mockMvc.perform(formLogin("/login").user("email", "ngo1@foodshare.local").password("Ngo@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/ngo/dashboard"));

        mockMvc.perform(formLogin("/login").user("email", "vol1@foodshare.local").password("Vol@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/volunteer/dashboard"));
    }

    @Test
    @WithUserDetails("donor1@foodshare.local")
    void donorCannotAccessAdminOrNgoDashboards() throws Exception {
        mockMvc.perform(get("/donor/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/ngo/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/volunteer/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("admin@foodshare.local")
    void adminPagesAndCsvExportWork() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/ngos")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/users")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/donations")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/analytics")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/complaints")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }

    @Test
    @WithUserDetails("donor1@foodshare.local")
    void allDonorAndSharedPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/donor/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/donor/donations/new")).andExpect(status().isOk());
        mockMvc.perform(get("/donor/donations")).andExpect(status().isOk());
        mockMvc.perform(get("/profile")).andExpect(status().isOk());
        mockMvc.perform(get("/notifications")).andExpect(status().isOk());
        mockMvc.perform(get("/feedback")).andExpect(status().isOk());
        Long sampleId = donationRepository.findAllByOrderByCreatedAtDesc().get(0).getId();
        User donor = userService.getUserByEmail("donor1@foodshare.local");
        Long donorDonationId = donationService.getDonationsByDonor(userService.getDonorProfile(donor)).get(0).getId();
        assertNotNull(sampleId);
        mockMvc.perform(get("/donations/" + donorDonationId + "/track")).andExpect(status().isOk());
    }

    @Test
    @WithUserDetails("ngo1@foodshare.local")
    void allNgoPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/ngo/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/ngo/available")).andExpect(status().isOk());
        mockMvc.perform(get("/ngo/matches")).andExpect(status().isOk());
        mockMvc.perform(get("/ngo/requirements")).andExpect(status().isOk());
    }

    @Test
    @WithUserDetails("vol1@foodshare.local")
    void allVolunteerPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/volunteer/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/volunteer/assignments")).andExpect(status().isOk());
    }

    @Test
    void fullEndToEndDonationWorkflowAndDoubleAcceptPrevention() {
        User donor = userService.getUserByEmail("donor1@foodshare.local");
        User ngo1 = userService.getUserByEmail("ngo1@foodshare.local");
        User ngo2 = userService.getUserByEmail("ngo2@foodshare.local");
        User vol1 = userService.getUserByEmail("vol1@foodshare.local");
        VolunteerProfile volProfile = userService.getVolunteerProfile(vol1);

        // 1. Create valid VEG donation in Hanamkonda, Warangal
        DonationFormDto dto = buildValidDonationDto(FoodType.VEG, "12.00");
        FoodDonation donation = donationService.createDonation(donor, dto, null);
        assertEquals(DonationStatus.MATCHED, donation.getStatus());

        // 2. Verify smart matching scores ranked valid NGOs between 0 and 100
        List<DonationMatch> matches = matchingService.getMatchesForDonation(donation);
        assertTrue(matches.size() >= 2, "Expected at least 2 verified Warangal NGOs to match");
        assertTrue(matches.get(0).getTotalScore().doubleValue() > 0 && matches.get(0).getTotalScore().doubleValue() <= 100);
        assertTrue(matches.get(0).getTotalScore().compareTo(matches.get(1).getTotalScore()) >= 0);

        // 3. First NGO accepts
        FoodDonation accepted = donationService.acceptDonationByNgo(donation.getId(), ngo1, "Will inspect on pickup");
        assertEquals(DonationStatus.ACCEPTED, accepted.getStatus());

        // 4. Second NGO MUST be blocked from accepting the same donation
        assertThrows(BusinessException.class, () ->
                donationService.acceptDonationByNgo(donation.getId(), ngo2, "Trying to double claim"));

        // 5. NGO assigns volunteer
        PickupAssignment pa = assignmentService.assignVolunteer(donation.getId(), volProfile.getId(), ngo1, "Check seal");
        assertEquals(DonationStatus.VOLUNTEER_ASSIGNED, donationService.getById(donation.getId()).getStatus());

        // 6. Volunteer accepts, picks up, marks in transit, and delivers
        assignmentService.volunteerRespond(pa.getId(), vol1, true, null);
        assignmentService.updatePickupStatus(pa.getId(), vol1, AssignmentStatus.PICKED_UP, "Hot and sealed");
        assignmentService.updatePickupStatus(pa.getId(), vol1, AssignmentStatus.IN_TRANSIT, null);
        assignmentService.updatePickupStatus(pa.getId(), vol1, AssignmentStatus.DELIVERED, "Delivered safely");
        assertEquals(DonationStatus.DELIVERED, donationService.getById(donation.getId()).getStatus());

        // 7. NGO confirms final delivery -> COMPLETED
        assignmentService.confirmDeliveryByNgo(donation.getId(), ngo1, "All meals inspected and distributed");
        assertEquals(DonationStatus.COMPLETED, donationService.getById(donation.getId()).getStatus());
    }

    @Test
    void pendingNgoCannotAcceptUntilAdminVerifies() {
        User donor = userService.getUserByEmail("donor4@foodshare.local");
        User pendingNgoUser = userService.getUserByEmail("ngo5@foodshare.local");
        User admin = userService.getUserByEmail("admin@foodshare.local");
        NgoProfile pendingNgo = userService.getNgoProfile(pendingNgoUser);

        DonationFormDto dto = buildValidDonationDto(FoodType.VEG, "10.00");
        dto.setCity("Hyderabad");
        dto.setLatitude(new BigDecimal("17.3480000"));
        dto.setLongitude(new BigDecimal("78.5500000"));
        FoodDonation donation = donationService.createDonation(donor, dto, null);

        assertEquals(VerificationStatus.PENDING, pendingNgo.getVerificationStatus());
        assertThrows(BusinessException.class, () ->
                donationService.acceptDonationByNgo(donation.getId(), pendingNgoUser, "Early attempt"));

        userService.verifyNgo(pendingNgo.getId(), VerificationStatus.VERIFIED, "Docs verified", admin);
        assertEquals(VerificationStatus.VERIFIED, ngoProfileRepository.findById(pendingNgo.getId()).orElseThrow().getVerificationStatus());

        FoodDonation accepted = donationService.acceptDonationByNgo(donation.getId(), pendingNgoUser, "Verified & accepted");
        assertEquals(DonationStatus.ACCEPTED, accepted.getStatus());
    }

    @Test
    void ngoRejectionTriggersFallbackToNextEligibleNgo() {
        User donor = userService.getUserByEmail("donor1@foodshare.local");
        DonationFormDto dto = buildValidDonationDto(FoodType.VEG, "10.00");
        FoodDonation donation = donationService.createDonation(donor, dto, null);
        List<DonationMatch> matches = matchingService.getMatchesForDonation(donation);
        assertTrue(matches.size() >= 2);

        User firstNgoUser = matches.get(0).getNgo().getUser();
        donationService.rejectDonationByNgo(donation.getId(), firstNgoUser, "Capacity full temporarily", false);

        List<DonationMatch> updated = matchingService.getMatchesForDonation(donation);
        assertEquals(MatchStatus.REJECTED, updated.get(0).getMatchStatus());
        assertEquals(MatchStatus.NOTIFIED, updated.get(1).getMatchStatus());
    }

    @Test
    void expiredDonationIsAutomaticallyBlockedBySchedulerLogic() {
        User donor = userService.getUserByEmail("donor1@foodshare.local");
        FoodDonation d = new FoodDonation();
        d.setDonor(userService.getDonorProfile(donor));
        d.setFoodName("Past Deadline Meal");
        d.setCategory(FoodCategory.COOKED_MEAL);
        d.setFoodType(FoodType.VEG);
        d.setQuantityKg(new BigDecimal("5.00"));
        d.setEstimatedMeals(12);
        d.setPreparedAt(LocalDateTime.now().minusHours(12));
        d.setPickupDeadline(LocalDateTime.now().minusHours(2));
        d.setStorageCondition(StorageCondition.HOT);
        d.setAllergenInfo("None known");
        d.setPickupAddress("Subedari, Warangal");
        d.setCity("Warangal");
        d.setLatitude(new BigDecimal("18.0001420"));
        d.setLongitude(new BigDecimal("79.5608560"));
        d.setStatus(DonationStatus.MATCHED);
        d = donationRepository.save(d);

        int expired = donationService.expireOverdueDonations();
        assertTrue(expired >= 1);
        assertEquals(DonationStatus.EXPIRED, donationService.getById(d.getId()).getStatus());
    }

    @Test
    void invalidPreparationAndDeadlineTimesAreRejected() {
        User donor = userService.getUserByEmail("donor1@foodshare.local");
        DonationFormDto dto = buildValidDonationDto(FoodType.VEG, "5.00");
        dto.setPickupDeadline(dto.getPreparedAt().minusHours(1));
        assertThrows(BusinessException.class, () -> donationService.createDonation(donor, dto, null));
    }

    @Test
    void registrationCreatesUserAndPreventsAdminSignup() {
        RegisterDto reg = new RegisterDto();
        reg.setFullName("Test Donor");
        reg.setEmail("newdonor@example.com");
        reg.setPassword("SecurePass1");
        reg.setConfirmPassword("SecurePass1");
        reg.setPhone("+91-9848999999");
        reg.setRole(Role.DONOR);
        reg.setAddress("Hanamkonda");
        reg.setCity("Warangal");
        User created = userService.registerUser(reg);
        assertNotNull(created.getId());
        assertNotEquals("SecurePass1", created.getPassword()); // Must be BCrypt hashed

        RegisterDto badAdmin = new RegisterDto();
        badAdmin.setRole(Role.ADMIN);
        badAdmin.setPassword("pass123");
        badAdmin.setConfirmPassword("pass123");
        badAdmin.setEmail("evil@example.com");
        assertThrows(BusinessException.class, () -> userService.registerUser(badAdmin));
    }

    @Test
    void analyticsReturnsCompleteChartDatasets() {
        Map<String, Object> stats = analyticsService.getAdminAnalytics();
        assertTrue(((Number) stats.get("totalDonations")).longValue() >= 20);
        assertNotNull(stats.get("monthLabels"));
        assertNotNull(stats.get("categoryLabels"));
        assertNotNull(stats.get("statusLabels"));
    }

    private DonationFormDto buildValidDonationDto(FoodType foodType, String qty) {
        DonationFormDto dto = new DonationFormDto();
        dto.setFoodName("Fresh Veg Pulao & Dal");
        dto.setDescription("Sealed stainless-steel containers");
        dto.setCategory(FoodCategory.COOKED_MEAL);
        dto.setFoodType(foodType);
        dto.setQuantityKg(new BigDecimal(qty));
        dto.setPreparedAt(LocalDateTime.now().minusMinutes(30));
        dto.setPickupDeadline(LocalDateTime.now().plusHours(4));
        dto.setStorageCondition(StorageCondition.HOT);
        dto.setHandlingInstructions("Keep warm and upright");
        dto.setAllergenInfo("Dairy (ghee)");
        dto.setSafetyDeclaredByDonor(true);
        dto.setPickupAddress("Subedari Road, Hanamkonda, Warangal");
        dto.setCity("Warangal");
        dto.setLatitude(new BigDecimal("18.0001420"));
        dto.setLongitude(new BigDecimal("79.5608560"));
        return dto;
    }
}
