package com.foodsharing.service;

import com.foodsharing.dto.NgoRequirementDto;
import com.foodsharing.dto.ProfileUpdateDto;
import com.foodsharing.dto.RegisterDto;
import com.foodsharing.entity.DonorProfile;
import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.User;
import com.foodsharing.entity.VolunteerProfile;
import com.foodsharing.entity.enums.*;
import com.foodsharing.exception.BusinessException;
import com.foodsharing.exception.ResourceNotFoundException;
import com.foodsharing.repository.DonorProfileRepository;
import com.foodsharing.repository.NgoProfileRepository;
import com.foodsharing.repository.UserRepository;
import com.foodsharing.repository.VolunteerProfileRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public UserService(UserRepository userRepository,
                       DonorProfileRepository donorProfileRepository,
                       NgoProfileRepository ngoProfileRepository,
                       VolunteerProfileRepository volunteerProfileRepository,
                       PasswordEncoder passwordEncoder,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional
    public User registerUser(RegisterDto dto) {
        if (dto.getRole() == Role.ADMIN) {
            throw new BusinessException("Public registration for Administrator role is not permitted.");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("Passwords do not match.");
        }
        String normalizedEmail = dto.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("An account with this email address already exists.");
        }

        // Default coordinates based on city if user didn't click map
        BigDecimal lat = dto.getLatitude();
        BigDecimal lon = dto.getLongitude();
        if (lat == null || lon == null) {
            if (dto.getCity() != null && dto.getCity().toLowerCase().contains("hyderabad")) {
                lat = new BigDecimal("17.3850440");
                lon = new BigDecimal("78.4866710");
            } else {
                lat = new BigDecimal("17.9689010");
                lon = new BigDecimal("79.5940540");
            }
        }

        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setPhone(dto.getPhone().trim());
        user.setRole(dto.getRole());
        user.setAddress(dto.getAddress().trim());
        user.setCity(dto.getCity().trim());
        user.setLatitude(lat);
        user.setLongitude(lon);
        user.setActive(true);
        user = userRepository.save(user);

        switch (dto.getRole()) {
            case DONOR -> createDonorProfile(user, dto);
            case NGO -> createNgoProfile(user, dto);
            case VOLUNTEER -> createVolunteerProfile(user, dto);
            default -> throw new BusinessException("Invalid registration role.");
        }

        notificationService.notifyUser(
                user,
                "Welcome to FoodShare!",
                "Your " + user.getRole().getDisplayName() + " account has been created successfully.",
                NotificationType.INFO,
                "USER",
                user.getId(),
                "/profile"
        );
        return user;
    }

    private void createDonorProfile(User user, RegisterDto dto) {
        DonorProfile profile = new DonorProfile();
        profile.setUser(user);
        profile.setDonorType(dto.getDonorType() != null ? dto.getDonorType() : DonorType.HOUSEHOLD);
        profile.setOrganizationName(trimToNull(dto.getDonorOrganizationName()));
        profile.setLandmark(trimToNull(dto.getLandmark()));
        donorProfileRepository.save(profile);
    }

    private void createNgoProfile(User user, RegisterDto dto) {
        String orgName = trimToNull(dto.getNgoOrganizationName());
        String regNum = trimToNull(dto.getRegistrationNumber());
        if (orgName == null) {
            throw new BusinessException("NGO Organization Name is required.");
        }
        if (regNum == null) {
            throw new BusinessException("NGO Registration Number is required for verification.");
        }
        if (ngoProfileRepository.existsByRegistrationNumberIgnoreCase(regNum)) {
            throw new BusinessException("An NGO with this registration number is already registered.");
        }

        NgoProfile profile = new NgoProfile();
        profile.setUser(user);
        profile.setOrganizationName(orgName);
        profile.setRegistrationNumber(regNum.toUpperCase());
        profile.setContactPerson(trimToNull(dto.getContactPerson()) != null ? dto.getContactPerson().trim() : user.getFullName());
        profile.setVerificationStatus(VerificationStatus.PENDING);
        BigDecimal cap = dto.getDailyCapacityKg() != null && dto.getDailyCapacityKg().compareTo(BigDecimal.ONE) >= 0
                ? dto.getDailyCapacityKg() : new BigDecimal("50.00");
        profile.setDailyCapacityKg(cap);
        profile.setCurrentAvailableCapacityKg(cap);
        profile.setPreferredFoodTypes(dto.getPreferredFoodTypes() != null ? dto.getPreferredFoodTypes() : FoodTypePreference.BOTH);
        if (dto.getPreferredCategories() != null && !dto.getPreferredCategories().isEmpty()) {
            profile.setPreferredCategories(dto.getPreferredCategories().stream().collect(Collectors.joining(",")));
        }
        profile.setBeneficiariesCount(dto.getBeneficiariesCount() != null && dto.getBeneficiariesCount() > 0 ? dto.getBeneficiariesCount() : 50);
        profile.setServiceRadiusKm(dto.getServiceRadiusKm() != null && dto.getServiceRadiusKm().compareTo(BigDecimal.ONE) >= 0
                ? dto.getServiceRadiusKm() : new BigDecimal("25.00"));
        profile.setMissionStatement(trimToNull(dto.getMissionStatement()));
        profile.setAcceptingDonations(true);
        profile = ngoProfileRepository.save(profile);

        notificationService.notifyAdmins(
                "New NGO Verification Pending",
                orgName + " (" + regNum + ") has submitted verification details for approval.",
                NotificationType.VERIFICATION,
                "NGO",
                profile.getId(),
                "/admin/ngos"
        );
    }

    private void createVolunteerProfile(User user, RegisterDto dto) {
        VolunteerProfile profile = new VolunteerProfile();
        profile.setUser(user);
        profile.setVehicleType(dto.getVehicleType() != null ? dto.getVehicleType() : VehicleType.MOTORBIKE);
        profile.setVehicleNumber(trimToNull(dto.getVehicleNumber()));
        profile.setIdProofType(trimToNull(dto.getIdProofType()));
        profile.setIdProofNumber(trimToNull(dto.getIdProofNumber()));
        profile.setMaxCapacityKg(dto.getMaxCapacityKg() != null && dto.getMaxCapacityKg().compareTo(BigDecimal.ONE) >= 0
                ? dto.getMaxCapacityKg() : new BigDecimal("25.00"));
        profile.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
        volunteerProfileRepository.save(profile);
    }

    @Transactional(readOnly = true)
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    @Transactional(readOnly = true)
    public DonorProfile getDonorProfile(User user) {
        return donorProfileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Donor profile not found."));
    }

    @Transactional(readOnly = true)
    public NgoProfile getNgoProfile(User user) {
        return ngoProfileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("NGO profile not found."));
    }

    @Transactional(readOnly = true)
    public VolunteerProfile getVolunteerProfile(User user) {
        return volunteerProfileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer profile not found."));
    }

    @Transactional
    public void updateProfile(User currentUser, ProfileUpdateDto dto) {
        User user = getUserById(currentUser.getId());
        user.setFullName(dto.getFullName().trim());
        user.setPhone(dto.getPhone().trim());
        user.setAddress(trimToNull(dto.getAddress()));
        user.setCity(trimToNull(dto.getCity()));
        if (dto.getLatitude() != null && dto.getLongitude() != null) {
            user.setLatitude(dto.getLatitude());
            user.setLongitude(dto.getLongitude());
        }
        userRepository.save(user);

        if (user.getRole() == Role.DONOR) {
            DonorProfile dp = getDonorProfile(user);
            if (dto.getDonorType() != null) dp.setDonorType(dto.getDonorType());
            dp.setOrganizationName(trimToNull(dto.getDonorOrganizationName()));
            dp.setLandmark(trimToNull(dto.getLandmark()));
            dp.setDefaultPickupNotes(trimToNull(dto.getDefaultPickupNotes()));
            donorProfileRepository.save(dp);
        } else if (user.getRole() == Role.VOLUNTEER) {
            VolunteerProfile vp = getVolunteerProfile(user);
            if (dto.getVehicleType() != null) vp.setVehicleType(dto.getVehicleType());
            vp.setVehicleNumber(trimToNull(dto.getVehicleNumber()));
            if (dto.getAvailabilityStatus() != null) vp.setAvailabilityStatus(dto.getAvailabilityStatus());
            if (dto.getMaxCapacityKg() != null && dto.getMaxCapacityKg().compareTo(BigDecimal.ONE) >= 0) {
                vp.setMaxCapacityKg(dto.getMaxCapacityKg());
            }
            volunteerProfileRepository.save(vp);
        }
    }

    @Transactional
    public void updateNgoRequirements(User ngoUser, NgoRequirementDto dto) {
        NgoProfile ngo = getNgoProfile(ngoUser);
        ngo.setOrganizationName(dto.getOrganizationName().trim());
        ngo.setContactPerson(dto.getContactPerson().trim());
        ngo.setDailyCapacityKg(dto.getDailyCapacityKg());
        ngo.setCurrentAvailableCapacityKg(dto.getCurrentAvailableCapacityKg().min(dto.getDailyCapacityKg()));
        ngo.setPreferredFoodTypes(dto.getPreferredFoodTypes());
        if (dto.getPreferredCategories() != null && !dto.getPreferredCategories().isEmpty()) {
            ngo.setPreferredCategories(String.join(",", dto.getPreferredCategories()));
        } else {
            ngo.setPreferredCategories("");
        }
        ngo.setOperatingHoursStart(dto.getOperatingHoursStart());
        ngo.setOperatingHoursEnd(dto.getOperatingHoursEnd());
        ngo.setAcceptingDonations(dto.isAcceptingDonations());
        ngo.setServiceRadiusKm(dto.getServiceRadiusKm());
        ngo.setBeneficiariesCount(dto.getBeneficiariesCount());
        ngo.setMissionStatement(trimToNull(dto.getMissionStatement()));
        ngoProfileRepository.save(ngo);
    }

    @Transactional
    public void verifyNgo(Long ngoId, VerificationStatus status, String notes, User admin) {
        NgoProfile ngo = ngoProfileRepository.findById(ngoId)
                .orElseThrow(() -> new ResourceNotFoundException("NGO not found."));
        ngo.setVerificationStatus(status);
        ngo.setVerificationNotes(trimToNull(notes));
        ngo.setVerifiedBy(admin);
        ngo.setVerifiedAt(LocalDateTime.now());
        ngoProfileRepository.save(ngo);

        String title = status == VerificationStatus.VERIFIED
                ? "NGO Verification Approved"
                : "NGO Verification " + status.getDisplayName();
        String msg = status == VerificationStatus.VERIFIED
                ? "Congratulations! " + ngo.getOrganizationName() + " is now verified and eligible to receive smart food donation matches."
                : "Your NGO verification status is now " + status.getDisplayName() + (notes != null && !notes.isBlank() ? ". Note: " + notes : ".");

        notificationService.notifyUser(ngo.getUser(), title, msg, NotificationType.VERIFICATION, "NGO", ngo.getId(), "/ngo/dashboard");
    }

    @Transactional
    public void toggleUserActive(Long userId, User admin) {
        User target = getUserById(userId);
        if (target.getId().equals(admin.getId())) {
            throw new BusinessException("You cannot deactivate your own administrator account.");
        }
        target.setActive(!target.isActive());
        userRepository.save(target);
    }

    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<NgoProfile> getAllNgos() {
        return ngoProfileRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<VolunteerProfile> getAllVolunteers() {
        return volunteerProfileRepository.findAllByOrderByCompletedPickupsCountDesc();
    }

    @Transactional(readOnly = true)
    public List<VolunteerProfile> getAvailableVolunteers() {
        return volunteerProfileRepository.findByAvailabilityStatusAndUserActiveTrueOrderByCompletedPickupsCountAsc(AvailabilityStatus.AVAILABLE);
    }

    private String trimToNull(String val) {
        if (val == null || val.trim().isEmpty()) {
            return null;
        }
        return val.trim();
    }
}
