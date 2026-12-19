package com.foodsharing.config;

import com.foodsharing.entity.*;
import com.foodsharing.entity.enums.*;
import com.foodsharing.repository.*;
import com.foodsharing.service.MatchingService;
import com.foodsharing.util.ImpactCalculatorUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seeds realistic demonstration data (Warangal & Hyderabad) on an empty database.
 * Disable with APP_SEED_ENABLED=false in production.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    private final UserRepository userRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final NgoProfileRepository ngoProfileRepository;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final FoodDonationRepository donationRepository;
    private final PickupAssignmentRepository assignmentRepository;
    private final DonationStatusHistoryRepository historyRepository;
    private final NotificationRepository notificationRepository;
    private final FeedbackRepository feedbackRepository;
    private final ComplaintRepository complaintRepository;
    private final MatchingService matchingService;
    private final PasswordEncoder passwordEncoder;
    private final ImpactCalculatorUtil impactCalculator;

    public DataInitializer(UserRepository userRepository,
                           DonorProfileRepository donorProfileRepository,
                           NgoProfileRepository ngoProfileRepository,
                           VolunteerProfileRepository volunteerProfileRepository,
                           FoodDonationRepository donationRepository,
                           PickupAssignmentRepository assignmentRepository,
                           DonationStatusHistoryRepository historyRepository,
                           NotificationRepository notificationRepository,
                           FeedbackRepository feedbackRepository,
                           ComplaintRepository complaintRepository,
                           MatchingService matchingService,
                           PasswordEncoder passwordEncoder,
                           ImpactCalculatorUtil impactCalculator) {
        this.userRepository = userRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.ngoProfileRepository = ngoProfileRepository;
        this.volunteerProfileRepository = volunteerProfileRepository;
        this.donationRepository = donationRepository;
        this.assignmentRepository = assignmentRepository;
        this.historyRepository = historyRepository;
        this.notificationRepository = notificationRepository;
        this.feedbackRepository = feedbackRepository;
        this.complaintRepository = complaintRepository;
        this.matchingService = matchingService;
        this.passwordEncoder = passwordEncoder;
        this.impactCalculator = impactCalculator;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            log.info("Sample data seeding is disabled.");
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Database already contains records; skipping sample data seeding.");
            return;
        }

        log.info("Seeding FoodShare demonstration data (Warangal & Hyderabad)...");
        LocalDateTime now = LocalDateTime.now();

        // 1. Admin
        User admin = createUser("Arjun Reddy (Admin)", "admin@foodshare.local", "Admin@123", "+91-9848000001",
                Role.ADMIN, "Kazipet Main Road, Warangal", "Warangal", "17.9784220", "79.5326450");

        // 2. Five Donors (3 Warangal, 2 Hyderabad)
        DonorProfile d1 = createDonor("Rajesh Sharma", "donor1@foodshare.local", "Donor@123", "+91-9848100001",
                "Subedari Road, Hanamkonda, Warangal", "Warangal", "18.0001420", "79.5608560",
                DonorType.RESTAURANT, "Spice Garden Family Restaurant", "Near Hanamkonda Bus Station");

        DonorProfile d2 = createDonor("Meena Kulkarni", "donor2@foodshare.local", "Donor@123", "+91-9848100002",
                "NIT Warangal Campus Road, Kazipet", "Warangal", "17.9835020", "79.5308310",
                DonorType.HOSTEL, "Kakatiya Engineering Hostel Mess", "Beside NIT Main Gate");

        DonorProfile d3 = createDonor("Vikram Rao", "donor3@foodshare.local", "Donor@123", "+91-9848100003",
                "Station Road, Warangal", "Warangal", "17.9689010", "79.5940540",
                DonorType.HOTEL, "Hotel Deccan Heritage", "Opposite Warangal Railway Station");

        DonorProfile d4 = createDonor("Priya Nair", "donor4@foodshare.local", "Donor@123", "+91-9848100004",
                "Road No 12, Banjara Hills, Hyderabad", "Hyderabad", "17.4126270", "78.4482510",
                DonorType.EVENT_ORGANIZER, "GreenLeaf Banquets & Events", "Near KBR Park Entrance");

        DonorProfile d5 = createDonor("Suresh Verma", "donor5@foodshare.local", "Donor@123", "+91-9848100005",
                "Madhapur Main Road, Hyderabad", "Hyderabad", "17.4482920", "78.3914850",
                DonorType.HOUSEHOLD, null, "Near Cyber Towers Signal");

        // 3. Five NGOs (4 Verified, 1 Pending verification)
        NgoProfile n1 = createNgo("Lakshmi Devi", "ngo1@foodshare.local", "Ngo@123", "+91-9848200001",
                "Nakkalagutta, Hanamkonda, Warangal", "Warangal", "18.0062140", "79.5663220",
                "Annapurna Seva Foundation", "TS-WGL-2019-1042", "Lakshmi Devi",
                VerificationStatus.VERIFIED, admin, "120", "95", FoodTypePreference.BOTH,
                "COOKED_MEAL,PACKAGED,GRAINS,FRUITS_VEGETABLES", 180, "30",
                "Serving hot nutritious meals daily to daily-wage families and orphanages across Hanamkonda & Warangal.");

        NgoProfile n2 = createNgo("Dr. Srinivas Rao", "ngo2@foodshare.local", "Ngo@123", "+91-9848200002",
                "Kazipet Dargah Road, Warangal", "Warangal", "17.9735120", "79.5210230",
                "Warangal Hope Trust", "TS-WGL-2020-2189", "Dr. Srinivas Rao",
                VerificationStatus.VERIFIED, admin, "80", "65", FoodTypePreference.VEG,
                "COOKED_MEAL,BAKERY,DAIRY,FRUITS_VEGETABLES", 120, "28",
                "Dedicated to feeding elderly shelters and school children in Kazipet.");

        NgoProfile n3 = createNgo("Ananya Deshmukh", "ngo3@foodshare.local", "Ngo@123", "+91-9848200003",
                "Ameerpet X Roads, Hyderabad", "Hyderabad", "17.4374610", "78.4482880",
                "Hyderabad Hunger Relief Society", "TS-HYD-2018-4410", "Ananya Deshmukh",
                VerificationStatus.VERIFIED, admin, "180", "140", FoodTypePreference.BOTH,
                "COOKED_MEAL,PACKAGED,BAKERY,GRAINS,BEVERAGES", 300, "35",
                "Rescuing banquet and restaurant surplus food across central Hyderabad.");

        NgoProfile n4 = createNgo("Farhan Ahmed", "ngo4@foodshare.local", "Ngo@123", "+91-9848200004",
                "Gachibowli Road, Hyderabad", "Hyderabad", "17.4400810", "78.3489150",
                "Sahaya Community Kitchen", "TS-HYD-2021-5521", "Farhan Ahmed",
                VerificationStatus.VERIFIED, admin, "100", "85", FoodTypePreference.BOTH,
                "COOKED_MEAL,PACKAGED,FRUITS_VEGETABLES,BAKERY", 160, "30",
                "Community-powered kitchen connecting tech-park surplus with migrant worker camps.");

        NgoProfile n5 = createNgo("Kavitha Reddy", "ngo5@foodshare.local", "Ngo@123", "+91-9848200005",
                "LB Nagar Ring Road, Hyderabad", "Hyderabad", "17.3457170", "78.5522290",
                "Asha Shelter & Care", "TS-HYD-2025-8891", "Kavitha Reddy",
                VerificationStatus.PENDING, null, "60", "60", FoodTypePreference.VEG,
                "COOKED_MEAL,GRAINS,DAIRY", 90, "20",
                "Newly registered shelter awaiting verification to receive daily vegetarian meals.");

        // 4. Five Volunteers (3 Warangal, 2 Hyderabad)
        VolunteerProfile v1 = createVolunteer("Kiran Kumar", "vol1@foodshare.local", "Vol@123", "+91-9848300001",
                "Hanamkonda Chowrasta, Warangal", "Warangal", "17.9992100", "79.5581400",
                VehicleType.MOTORBIKE, "TS-03-EC-4421", "Aadhaar", "XXXX-XXXX-4521", "30", n1, AvailabilityStatus.AVAILABLE);

        VolunteerProfile v2 = createVolunteer("Sai Teja", "vol2@foodshare.local", "Vol@123", "+91-9848300002",
                "Kazipet Town, Warangal", "Warangal", "17.9756200", "79.5284100",
                VehicleType.CAR, "TS-03-FG-8812", "Driving License", "TS03-2019-9981", "80", n2, AvailabilityStatus.BUSY);

        VolunteerProfile v3 = createVolunteer("Harsha Vardhan", "vol3@foodshare.local", "Vol@123", "+91-9848300003",
                "Warangal Fort Road, Warangal", "Warangal", "17.9562100", "79.6012300",
                VehicleType.VAN, "TS-03-HT-1104", "Aadhaar", "XXXX-XXXX-7789", "150", n1, AvailabilityStatus.AVAILABLE);

        VolunteerProfile v4 = createVolunteer("Divya Sri", "vol4@foodshare.local", "Vol@123", "+91-9848300004",
                "Punjagutta, Hyderabad", "Hyderabad", "17.4256100", "78.4519800",
                VehicleType.CAR, "TS-09-AB-5510", "Driving License", "TS09-2021-3342", "90", n3, AvailabilityStatus.AVAILABLE);

        VolunteerProfile v5 = createVolunteer("Rohit Goud", "vol5@foodshare.local", "Vol@123", "+91-9848300005",
                "Kondapur, Hyderabad", "Hyderabad", "17.4600200", "78.3568400",
                VehicleType.MOTORBIKE, "TS-07-JK-7742", "Aadhaar", "XXXX-XXXX-2214", "35", n4, AvailabilityStatus.AVAILABLE);

        // 5. Twenty Food Donations spanning statuses & last 5 months
        // Completed historical donations (months ago for rich analytics charts)
        seedCompleted(d1, n1, v1, "Vegetable Biryani & Raita", FoodCategory.COOKED_MEAL, FoodType.VEG, "28.00",
                StorageCondition.HOT, "Dairy (raita)", now.minusMonths(4).minusDays(3), admin);
        seedCompleted(d2, n2, v2, "Steamed Rice, Sambar & Poriyal", FoodCategory.COOKED_MEAL, FoodType.VEG, "35.00",
                StorageCondition.HOT, "Mustard seeds", now.minusMonths(4).minusDays(1), admin);
        seedCompleted(d4, n3, v4, "Assorted Banquet Curries & Naan", FoodCategory.COOKED_MEAL, FoodType.NON_VEG, "42.00",
                StorageCondition.HOT, "Gluten, Dairy, Nuts", now.minusMonths(3).minusDays(10), admin);
        seedCompleted(d3, n1, v3, "Morning Buffet Idli & Vada Trays", FoodCategory.COOKED_MEAL, FoodType.VEG, "22.50",
                StorageCondition.HOT, "None known", now.minusMonths(3).minusDays(4), admin);
        seedCompleted(d5, n4, v5, "Packaged Whole Wheat Bread & Buns", FoodCategory.BAKERY, FoodType.VEG, "12.00",
                StorageCondition.ROOM_TEMPERATURE, "Gluten, Wheat", now.minusMonths(2).minusDays(12), admin);
        seedCompleted(d1, n1, v1, "Chicken Dum Biryani (Sealed Trays)", FoodCategory.COOKED_MEAL, FoodType.NON_VEG, "30.00",
                StorageCondition.HOT, "None known", now.minusMonths(2).minusDays(5), admin);
        seedCompleted(d4, n3, v4, "Fresh Seasonal Fruit Baskets", FoodCategory.FRUITS_VEGETABLES, FoodType.VEG, "25.00",
                StorageCondition.REFRIGERATED, "None known", now.minusMonths(1).minusDays(18), admin);
        seedCompleted(d2, n2, v2, "Chapati, Dal Tadka & Jeera Rice", FoodCategory.COOKED_MEAL, FoodType.VEG, "32.00",
                StorageCondition.HOT, "Gluten (wheat)", now.minusMonths(1).minusDays(9), admin);
        seedCompleted(d3, n1, v3, "Sealed Curd Packets & Milk", FoodCategory.DAIRY, FoodType.VEG, "18.00",
                StorageCondition.REFRIGERATED, "Dairy", now.minusMonths(1).minusDays(2), admin);
        seedCompleted(d5, n4, v5, "Dry Rice & Lentil Ration Packs", FoodCategory.GRAINS, FoodType.VEG, "20.00",
                StorageCondition.ROOM_TEMPERATURE, "None known", now.minusDays(11), admin);
        seedCompleted(d1, n1, v1, "Paneer Butter Masala & Pulao", FoodCategory.COOKED_MEAL, FoodType.VEG, "24.00",
                StorageCondition.HOT, "Dairy, Cashews", now.minusDays(5), admin);

        // Active live donations (triggering Smart Matching algorithm right away!)
        FoodDonation m1 = createDonation(d1, "Fresh South Indian Lunch Boxes",
                "Surplus sealed veg meal boxes prepared for corporate lunch order cancellation.",
                FoodCategory.COOKED_MEAL, FoodType.VEG, "18.00", "/images/sample-veg-meal.svg",
                now.minusHours(1), now.plusHours(6), StorageCondition.HOT,
                "Keep insulated containers upright; deliver before 8 PM.", "Contains dairy (ghee) and mustard seeds",
                DonationStatus.UNDER_VALIDATION, null);
        matchingService.matchDonationToEligibleNgos(m1);

        FoodDonation m2 = createDonation(d4, "Wedding Reception Veg & Paneer Meals",
                "Untouched chafing dish portions hygienically transferred into food-grade steel vessels.",
                FoodCategory.COOKED_MEAL, FoodType.VEG, "40.00", "/images/sample-veg-meal.svg",
                now.minusHours(2), now.plusHours(5), StorageCondition.HOT,
                "Inspect seal and aroma on pickup. Refrigerate if not served within 2 hrs.", "Dairy, Tree Nuts",
                DonationStatus.UNDER_VALIDATION, null);
        matchingService.matchDonationToEligibleNgos(m2);

        FoodDonation m3 = createDonation(d2, "Evening Bakery Loaves & Sandwiches",
                "Extra veg sandwiches and baked buns from hostel canteen.",
                FoodCategory.BAKERY, FoodType.VEG, "10.00", null,
                now.minusHours(2), now.plusHours(8), StorageCondition.REFRIGERATED,
                "Keep chilled during transit.", "Gluten, Dairy",
                DonationStatus.UNDER_VALIDATION, null);
        matchingService.matchDonationToEligibleNgos(m3);

        // Accepted (awaiting volunteer assignment)
        FoodDonation acc = createDonation(d3, "Hotel Banquet Rice & Dal Fry",
                "Freshly packed veg dinner portions ready at Hotel Deccan Heritage loading bay.",
                FoodCategory.COOKED_MEAL, FoodType.VEG, "26.00", null,
                now.minusHours(1), now.plusHours(7), StorageCondition.HOT,
                "Collect from rear kitchen gate.", "None known",
                DonationStatus.ACCEPTED, n1);
        recordHistory(acc, DonationStatus.MATCHED, DonationStatus.ACCEPTED, n1.getUser(), "Accepted by Annapurna Seva Foundation. Volunteer assignment pending.", now.minusMinutes(25));

        // Volunteer Assigned
        FoodDonation va = createDonation(d2, "NIT Hostel Breakfast Pongal & Chutney",
                "Hot pongal and sealed chutney tubs ready for pickup.",
                FoodCategory.COOKED_MEAL, FoodType.VEG, "16.00", null,
                now.minusHours(2), now.plusHours(4), StorageCondition.HOT,
                "Confirm container temperature on arrival.", "Peanuts (chutney)",
                DonationStatus.VOLUNTEER_ASSIGNED, n2);
        createAssignment(va, n2, v2, AssignmentStatus.ASSIGNED, now.minusMinutes(15));
        recordHistory(va, DonationStatus.ACCEPTED, DonationStatus.VOLUNTEER_ASSIGNED, n2.getUser(), "Assigned volunteer Sai Teja (Car).", now.minusMinutes(15));

        // In Transit
        FoodDonation tr = createDonation(d4, "Packaged Juice & Biscuit Cartons",
                "Conference refreshment surplus with intact factory seals.",
                FoodCategory.PACKAGED, FoodType.VEG, "15.00", null,
                now.minusHours(3), now.plusHours(18), StorageCondition.ROOM_TEMPERATURE,
                "Check best-before dates printed on cartons.", "Gluten (biscuits)",
                DonationStatus.IN_TRANSIT, n3);
        PickupAssignment paTr = createAssignment(tr, n3, v4, AssignmentStatus.IN_TRANSIT, now.minusMinutes(40));
        paTr.setAcceptedAt(now.minusMinutes(35));
        paTr.setPickedUpAt(now.minusMinutes(20));
        paTr.setInTransitAt(now.minusMinutes(10));
        assignmentRepository.save(paTr);
        recordHistory(tr, DonationStatus.PICKED_UP, DonationStatus.IN_TRANSIT, v4.getUser(), "Picked up from Banjara Hills; en route to Ameerpet.", now.minusMinutes(10));

        // Delivered (awaiting NGO confirm)
        FoodDonation del = createDonation(d5, "Surplus Non-Veg Chicken Curry & Rice",
                "Fresh home-catered celebration leftovers packed safely in airtight boxes.",
                FoodCategory.COOKED_MEAL, FoodType.NON_VEG, "14.00", null,
                now.minusHours(3), now.plusHours(2), StorageCondition.HOT,
                "Serve promptly after inspection.", "None known",
                DonationStatus.DELIVERED, n4);
        PickupAssignment paDel = createAssignment(del, n4, v5, AssignmentStatus.DELIVERED, now.minusHours(1));
        paDel.setAcceptedAt(now.minusMinutes(50));
        paDel.setPickedUpAt(now.minusMinutes(35));
        paDel.setDeliveredAt(now.minusMinutes(5));
        assignmentRepository.save(paDel);
        recordHistory(del, DonationStatus.IN_TRANSIT, DonationStatus.DELIVERED, v5.getUser(), "Delivered to Sahaya Community Kitchen. Awaiting confirmation.", now.minusMinutes(5));

        // Expired donation (historical)
        FoodDonation exp = createDonation(d3, "Unclaimed Evening Samosas & Snacks",
                "Snacks left over after tea seminar; no volunteer reached before deadline.",
                FoodCategory.BAKERY, FoodType.VEG, "8.00", null,
                now.minusDays(2).minusHours(6), now.minusDays(2), StorageCondition.ROOM_TEMPERATURE,
                "Do not consume after deadline.", "Gluten",
                DonationStatus.EXPIRED, null);
        recordHistory(exp, DonationStatus.MATCHED, DonationStatus.EXPIRED, null, "Automatically expired by system scheduler after pickup deadline passed.", now.minusDays(2).plusMinutes(1));

        // Cancelled donation
        FoodDonation can = createDonation(d5, "Mixed Vegetable Curry (Cancelled)",
                "Family cancelled donation because guests arrived unexpectedly.",
                FoodCategory.COOKED_MEAL, FoodType.VEG, "6.00", null,
                now.minusDays(3).minusHours(1), now.minusDays(3).plusHours(5), StorageCondition.HOT,
                "N/A", "None known",
                DonationStatus.CANCELLED, null);
        can.setCancellationReason("Food was consumed by unexpected guests.");
        donationRepository.save(can);
        recordHistory(can, DonationStatus.POSTED, DonationStatus.CANCELLED, d5.getUser(), "Cancelled by donor.", now.minusDays(3));

        // Seed sample feedback & complaint
        Feedback fb1 = new Feedback();
        fb1.setUser(d1.getUser());
        fb1.setDonation(m1);
        fb1.setRating(5);
        fb1.setSubject("Super smooth matching!");
        fb1.setComments("Our restaurant surplus was matched to Annapurna Seva Foundation in seconds. Volunteers arrived promptly with insulated bags.");
        feedbackRepository.save(fb1);

        Feedback fb2 = new Feedback();
        fb2.setUser(n1.getUser());
        fb2.setRating(5);
        fb2.setSubject("Clear allergen & safety details");
        fb2.setComments("Having preparation time, storage notes, and allergen declarations right on the match card helps us keep our beneficiaries safe.");
        feedbackRepository.save(fb2);

        Complaint comp = new Complaint();
        comp.setUser(n2.getUser());
        comp.setDonation(exp);
        comp.setCategory(ComplaintCategory.DELAYED_PICKUP);
        comp.setSubject("Late pickup notification on weekend evening");
        comp.setDescription("We received an assignment request close to the pickup deadline and had limited time to dispatch a volunteer.");
        comp.setStatus(ComplaintStatus.OPEN);
        complaintRepository.save(comp);

        // Welcome admin notification
        Notification adminNotif = new Notification();
        adminNotif.setUser(admin);
        adminNotif.setTitle("1 NGO Awaiting Verification");
        adminNotif.setMessage("Asha Shelter & Care (TS-HYD-2025-8891) has submitted verification details for review.");
        adminNotif.setType(NotificationType.VERIFICATION);
        adminNotif.setLinkUrl("/admin/ngos");
        notificationRepository.save(adminNotif);

        log.info("Sample data seeded successfully: 1 admin, 5 donors, 5 NGOs, 5 volunteers, 20 donations.");
    }

    private User createUser(String name, String email, String rawPass, String phone, Role role,
                            String address, String city, String lat, String lon) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(rawPass));
        u.setPhone(phone);
        u.setRole(role);
        u.setAddress(address);
        u.setCity(city);
        u.setLatitude(new BigDecimal(lat));
        u.setLongitude(new BigDecimal(lon));
        u.setActive(true);
        return userRepository.save(u);
    }

    private DonorProfile createDonor(String name, String email, String pass, String phone,
                                     String address, String city, String lat, String lon,
                                     DonorType type, String orgName, String landmark) {
        User u = createUser(name, email, pass, phone, Role.DONOR, address, city, lat, lon);
        DonorProfile dp = new DonorProfile();
        dp.setUser(u);
        dp.setDonorType(type);
        dp.setOrganizationName(orgName);
        dp.setLandmark(landmark);
        return donorProfileRepository.save(dp);
    }

    private NgoProfile createNgo(String name, String email, String pass, String phone,
                                 String address, String city, String lat, String lon,
                                 String orgName, String regNo, String contact,
                                 VerificationStatus status, User verifiedBy,
                                 String dailyCap, String availCap, FoodTypePreference pref,
                                 String categories, int beneficiaries, String radiusKm, String mission) {
        User u = createUser(name, email, pass, phone, Role.NGO, address, city, lat, lon);
        NgoProfile n = new NgoProfile();
        n.setUser(u);
        n.setOrganizationName(orgName);
        n.setRegistrationNumber(regNo);
        n.setContactPerson(contact);
        n.setVerificationStatus(status);
        if (verifiedBy != null) {
            n.setVerifiedBy(verifiedBy);
            n.setVerifiedAt(LocalDateTime.now().minusMonths(2));
        }
        n.setDailyCapacityKg(new BigDecimal(dailyCap));
        n.setCurrentAvailableCapacityKg(new BigDecimal(availCap));
        n.setPreferredFoodTypes(pref);
        n.setPreferredCategories(categories);
        n.setBeneficiariesCount(beneficiaries);
        n.setServiceRadiusKm(new BigDecimal(radiusKm));
        n.setMissionStatement(mission);
        n.setAcceptingDonations(true);
        return ngoProfileRepository.save(n);
    }

    private VolunteerProfile createVolunteer(String name, String email, String pass, String phone,
                                             String address, String city, String lat, String lon,
                                             VehicleType vehicle, String vehNo, String idType, String idNo,
                                             String maxCap, NgoProfile ngo, AvailabilityStatus status) {
        User u = createUser(name, email, pass, phone, Role.VOLUNTEER, address, city, lat, lon);
        VolunteerProfile v = new VolunteerProfile();
        v.setUser(u);
        v.setVehicleType(vehicle);
        v.setVehicleNumber(vehNo);
        v.setIdProofType(idType);
        v.setIdProofNumber(idNo);
        v.setMaxCapacityKg(new BigDecimal(maxCap));
        v.setAssignedNgo(ngo);
        v.setAvailabilityStatus(status);
        return volunteerProfileRepository.save(v);
    }

    private FoodDonation createDonation(DonorProfile donor, String foodName, String desc,
                                        FoodCategory category, FoodType foodType, String qty, String img,
                                        LocalDateTime preparedAt, LocalDateTime deadline,
                                        StorageCondition storage, String handling, String allergen,
                                        DonationStatus status, NgoProfile acceptedNgo) {
        return createDonation(donor, foodName, desc, category, foodType, qty, img,
                preparedAt, deadline, storage, handling, allergen, status, acceptedNgo, LocalDateTime.now());
    }

    private FoodDonation createDonation(DonorProfile donor, String foodName, String desc,
                                        FoodCategory category, FoodType foodType, String qty, String img,
                                        LocalDateTime preparedAt, LocalDateTime deadline,
                                        StorageCondition storage, String handling, String allergen,
                                        DonationStatus status, NgoProfile acceptedNgo, LocalDateTime createdAt) {
        FoodDonation d = new FoodDonation();
        d.setDonor(donor);
        d.setAcceptedNgo(acceptedNgo);
        d.setFoodName(foodName);
        d.setDescription(desc);
        d.setCategory(category);
        d.setFoodType(foodType);
        d.setQuantityKg(new BigDecimal(qty));
        d.setEstimatedMeals(impactCalculator.estimateMeals(new BigDecimal(qty)));
        d.setImagePath(img);
        d.setPreparedAt(preparedAt);
        d.setPickupDeadline(deadline);
        d.setStorageCondition(storage);
        d.setHandlingInstructions(handling);
        d.setAllergenInfo(allergen);
        d.setSafetyDeclaredByDonor(true);
        d.setPickupAddress(donor.getUser().getAddress());
        d.setCity(donor.getUser().getCity());
        d.setLatitude(donor.getUser().getLatitude());
        d.setLongitude(donor.getUser().getLongitude());
        d.setStatus(status);
        d.setCreatedAt(createdAt);
        d.setUpdatedAt(createdAt);
        d = donationRepository.save(d);

        donor.setTotalDonationsCount(donor.getTotalDonationsCount() + 1);
        if (status != DonationStatus.CANCELLED && status != DonationStatus.EXPIRED && status != DonationStatus.REJECTED) {
            donor.setTotalDonatedKg(donor.getTotalDonatedKg().add(d.getQuantityKg()));
        }
        donorProfileRepository.save(donor);

        recordHistory(d, null, DonationStatus.POSTED, donor.getUser(), "Donation posted with handling & allergen info.", preparedAt.plusMinutes(15));
        return d;
    }

    private void seedCompleted(DonorProfile donor, NgoProfile ngo, VolunteerProfile vol,
                               String name, FoodCategory category, FoodType type, String qty,
                               StorageCondition storage, String allergen, LocalDateTime when, User admin) {
        FoodDonation d = createDonation(donor, name, "Successfully rescued and distributed surplus food.",
                category, type, qty, null, when.minusHours(2), when.plusHours(5),
                storage, "Physical safety check passed at pickup and delivery.", allergen,
                DonationStatus.COMPLETED, ngo, when);

        PickupAssignment pa = createAssignment(d, ngo, vol, AssignmentStatus.COMPLETED, when.plusMinutes(30));
        pa.setAcceptedAt(when.plusMinutes(40));
        pa.setPickedUpAt(when.plusHours(1));
        pa.setInTransitAt(when.plusHours(1).plusMinutes(15));
        pa.setDeliveredAt(when.plusHours(2));
        pa.setCompletedAt(when.plusHours(2).plusMinutes(15));
        pa.setDeliveryNotes("Received in good hygienic condition and distributed.");
        assignmentRepository.save(pa);

        ngo.setTotalReceivedKg(ngo.getTotalReceivedKg().add(d.getQuantityKg()));
        ngoProfileRepository.save(ngo);
        vol.setCompletedPickupsCount(vol.getCompletedPickupsCount() + 1);
        vol.setTotalRescuedKg(vol.getTotalRescuedKg().add(d.getQuantityKg()));
        volunteerProfileRepository.save(vol);

        recordHistory(d, DonationStatus.DELIVERED, DonationStatus.COMPLETED, ngo.getUser(),
                "Delivery confirmed by " + ngo.getOrganizationName() + ". Meals distributed.", when.plusHours(2).plusMinutes(15));
    }

    private PickupAssignment createAssignment(FoodDonation d, NgoProfile ngo, VolunteerProfile vol,
                                              AssignmentStatus status, LocalDateTime assignedAt) {
        PickupAssignment pa = new PickupAssignment();
        pa.setDonation(d);
        pa.setNgo(ngo);
        pa.setVolunteer(vol);
        pa.setAssignmentStatus(status);
        pa.setAssignedAt(assignedAt);
        pa.setPickupNotes("Verify packaging & temperature before loading.");
        return assignmentRepository.save(pa);
    }

    private void recordHistory(FoodDonation d, DonationStatus from, DonationStatus to,
                               User actor, String notes, LocalDateTime at) {
        DonationStatusHistory h = new DonationStatusHistory();
        h.setDonation(d);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedByUser(actor);
        h.setChangedByRole(actor != null ? actor.getRole().name() : "SYSTEM");
        h.setNotes(notes);
        h.setCreatedAt(at);
        historyRepository.save(h);
    }
}
