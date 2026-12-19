# Left Over Food Sharing Platform (`FoodShare`)

A complete, responsive, full-stack web application built as a **final-year BTech capstone project** that connects surplus food donors (restaurants, hotels, hostels, event organizers, and households) with **verified NGOs** and **volunteers** using a weighted smart food matching algorithm, food safety controls, interactive maps, live status tracking, and analytics dashboards.

---

## 1. Project Overview

Every day, safe edible surplus food from restaurants, college hostels, hotels, weddings, and homes is wasted while local shelters and community kitchens face shortages. **FoodShare** automates the discovery, safety verification, matching, dispatch, and delivery tracking of surplus food donations—currently pre-seeded with realistic demonstration data across **Warangal and Hyderabad, Telangana**.

---

## 2. Key Features

- **Four Role-Based Dashboards** (Spring Security):
  - **Donor**: Post surplus food with photos, veg/non-veg type, category, preparation time, pickup deadline, storage conditions, allergens, and Leaflet map pin; track donation progress; view donation history and CO₂/water impact; cancel pending listings.
  - **NGO**: Submit organization registration details for admin verification; manage capacity, operating hours, service radius, and food preferences; inspect smart-matched requests with score breakdowns; accept or decline (including safety rejections with auto-fallback to the next eligible NGO); assign available volunteers; confirm final delivery.
  - **Volunteer**: View assigned pickup requests with donor & NGO locations on Leaflet maps; accept or decline assignments; update pickup status (`Picked Up` → `In Transit` → `Delivered`).
  - **Admin**: Verify or reject NGO registrations; suspend/activate user accounts; monitor all donations (including expired & cancelled); trigger expiration checks; resolve complaints & review feedback; view Chart.js analytics; export monthly or full CSV food rescue reports.
- **Weighted Smart Food Matching Algorithm** (0–100 score):
  - Filters ineligible NGOs first (verification status, active flag, accepting donations, remaining capacity, veg/non-veg compatibility, pickup deadline, service radius).
  - Scores eligible NGOs using **Haversine geographical distance**:
    - Distance: **30%**
    - NGO food requirement & capacity fit: **25%**
    - Pickup deadline urgency: **20%**
    - NGO availability & operating hours: **15%**
    - Food type compatibility: **10%**
  - Uses database locking (`PESSIMISTIC_WRITE` + JPA `@Version`) so two NGOs can never accept the same donation simultaneously.
  - Automatically offers declined donations to the next highest-ranked eligible NGO.
- **Food Safety Management**:
  - Validates preparation time, pickup deadline, storage conditions, and mandatory allergen disclosures.
  - Explicitly avoids automatically certifying food safe based only on images or timestamps.
  - Scheduled Spring Boot task (`DonationExpirationScheduler`) automatically marks overdue donations as `EXPIRED`.
  - Maintains a complete audit log (`donation_status_history`).
- **12-Status Tracking Timeline & Live Polling**:
  - `POSTED`, `UNDER_VALIDATION`, `MATCHED`, `ACCEPTED`, `VOLUNTEER_ASSIGNED`, `PICKED_UP`, `IN_TRANSIT`, `DELIVERED`, `COMPLETED`, `REJECTED`, `CANCELLED`, `EXPIRED`.
  - JavaScript polling refreshes notification counts and donation tracking states automatically.
- **Interactive Maps & Analytics**:
  - **Leaflet + OpenStreetMap** for pinning donor locations, discovering nearby food, and viewing pickup-to-NGO routes.
  - **Chart.js** for monthly rescue volume (line), monthly donation count (bar), category distribution (doughnut), and status distribution (pie).

---

## 3. Technology Stack

| Layer | Technology |
| --- | --- |
| Frontend | HTML5, CSS3, JavaScript |
| Template Engine | Thymeleaf (with Spring Security extras & reusable fragments) |
| Backend | Java 17+, Spring Boot 3.3.5 |
| Security | Spring Security 6 (Session-based login, BCrypt, CSRF protection, RBAC) |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL (`leftover_food_sharing`) |
| Build Tool | Apache Maven |
| Charts | Chart.js 4 |
| Maps | Leaflet 1.9 + OpenStreetMap |

*(H2 is included strictly in Maven `test` scope for running automated integration tests without requiring a running MySQL instance.)*

---

## 4. System Architecture (Layered MVC)

```text
leftover-food-sharing-platform/
├── src/main/java/com/foodsharing/
│   ├── FoodSharingApplication.java
│   ├── config/          (SecurityConfig, WebConfig, DataInitializer)
│   ├── controller/      (Home, Auth, Donor, Ngo, Volunteer, Admin, Shared, Api, GlobalModelAdvice)
│   ├── service/         (Donation, Matching, Assignment, User, Analytics, Notification, Feedback)
│   ├── repository/      (Spring Data JPA repositories for all 11 tables)
│   ├── entity/          (JPA entities + entity/enums/)
│   ├── dto/             (Form & validation DTOs)
│   ├── security/        (CustomUserDetails, CustomUserDetailsService, RoleBasedSuccessHandler)
│   ├── exception/       (GlobalExceptionHandler, BusinessException, ResourceNotFoundException)
│   ├── scheduler/       (DonationExpirationScheduler)
│   └── util/            (HaversineUtil, ImpactCalculatorUtil, FileUploadUtil)
├── src/main/resources/
│   ├── templates/       (fragments/, auth/, donor/, ngo/, volunteer/, admin/, index, about, tracking, profile, notifications, feedback, error)
│   ├── static/          (css/style.css, js/app.js, images/)
│   └── application.properties
├── src/test/            (HaversineUtilTest, FoodSharingIntegrationTest)
├── database.sql
├── pom.xml
└── README.md
```

---

## 5. Database Setup (MySQL)

1. Start your local **MySQL 8.x** server.
2. Create the database and schema by executing [`database.sql`](database.sql):
   ```bash
   mysql -u root -p < database.sql
   ```
   *(Alternatively, Hibernate `ddl-auto=update` with `createDatabaseIfNotExist=true` in `application.properties` creates tables automatically when the app starts if the user has privileges.)*
3. Database tables created (`leftover_food_sharing`):
   - `users`
   - `donor_profiles`
   - `ngo_profiles`
   - `volunteer_profiles`
   - `food_donations`
   - `donation_matches`
   - `pickup_assignments`
   - `donation_status_history`
   - `notifications`
   - `feedback`
   - `complaints`

---

## 6. Installation & Running Instructions

### Prerequisites
- **Java 17** or newer (`java -version`)
- **Apache Maven 3.8+** (`mvn -version`)
- **MySQL 8.0+**

### Environment Variables (Required — No Hardcoded Secrets)

Set your database credentials before starting the application:

**Windows (PowerShell):**
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:DB_URL="jdbc:mysql://localhost:3306/leftover_food_sharing?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&createDatabaseIfNotExist=true"
```

**macOS / Linux (Bash):**
```bash
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
```

Optional environment variables:
- `SERVER_PORT` (default: `8080`)
- `APP_SEED_ENABLED` (default: `true` — seeds demo data once on an empty database)
- `UPLOAD_DIR` (default: `uploads`)
- `JPA_DDL_AUTO` (default: `update`)

### Build, Test & Run

```bash
# Run automated unit and integration tests
mvn test

# Package the executable JAR
mvn clean package

# Run the application
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

---

## 7. Development-Only Demo Login Credentials

Sample data is automatically loaded on first run against an empty database (`1 Admin`, `5 Donors`, `5 NGOs [4 verified, 1 pending]`, `5 Volunteers`, `20 Food Donations` across Warangal & Hyderabad).

| Role | Email | Password | Notes |
| --- | --- | --- | --- |
| **Admin** | `admin@foodshare.local` | `Admin@123` | Full dashboard, NGO verification & reports |
| **Donor (Restaurant)** | `donor1@foodshare.local` | `Donor@123` | Spice Garden, Hanamkonda, Warangal |
| **Donor (Hostel)** | `donor2@foodshare.local` | `Donor@123` | Kakatiya Engineering Hostel, Kazipet |
| **Donor (Hotel)** | `donor3@foodshare.local` | `Donor@123` | Hotel Deccan Heritage, Warangal |
| **Donor (Event)** | `donor4@foodshare.local` | `Donor@123` | GreenLeaf Banquets, Hyderabad |
| **Donor (Household)** | `donor5@foodshare.local` | `Donor@123` | Madhapur, Hyderabad |
| **NGO (Verified)** | `ngo1@foodshare.local` | `Ngo@123` | Annapurna Seva Foundation, Warangal |
| **NGO (Verified, Veg)** | `ngo2@foodshare.local` | `Ngo@123` | Warangal Hope Trust, Kazipet |
| **NGO (Verified)** | `ngo3@foodshare.local` | `Ngo@123` | Hyderabad Hunger Relief Society |
| **NGO (Verified)** | `ngo4@foodshare.local` | `Ngo@123` | Sahaya Community Kitchen, Gachibowli |
| **NGO (Pending Verification)** | `ngo5@foodshare.local` | `Ngo@123` | Asha Shelter & Care (test admin approval!) |
| **Volunteer** | `vol1@foodshare.local` | `Vol@123` | Kiran Kumar (Motorbike, Warangal) |
| **Volunteer** | `vol2@foodshare.local` | `Vol@123` | Sai Teja (Car, Warangal) |
| **Volunteer** | `vol3@foodshare.local` | `Vol@123` | Harsha Vardhan (Van, Warangal) |
| **Volunteer** | `vol4@foodshare.local` | `Vol@123` | Divya Sri (Car, Hyderabad) |
| **Volunteer** | `vol5@foodshare.local` | `Vol@123` | Rohit Goud (Motorbike, Hyderabad) |

> **Security Note:** These credentials are strictly for local capstone development and demonstration. Set `APP_SEED_ENABLED=false` and rotate credentials in any non-development deployment.

---

## 8. Running Tests

The automated test suite (`src/test/java/com/foodsharing/`) validates:
- Haversine distance accuracy (`HaversineUtilTest`)
- Sample data seeding (1 admin, 5 donors, 5 NGOs, 5 volunteers, 20 donations)
- Public page rendering & role-based login redirection
- Unauthorized cross-role access denial (`403 Forbidden`)
- Admin pages & CSV report export
- Full end-to-end donation workflow (Post → Smart Match → Accept → Block Double-Accept → Volunteer Assign → Picked Up → In Transit → Delivered → Confirm Completed)
- Pending NGO verification blocking until admin approval
- NGO rejection fallback to next eligible NGO
- Scheduled expiration blocking overdue donations
- Preparation time / deadline safety validation
- BCrypt password hashing & blocking public `ADMIN` signup
- Chart.js analytics dataset generation
