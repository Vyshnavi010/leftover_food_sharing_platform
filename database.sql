-- ============================================================================
-- Left Over Food Sharing Platform - MySQL Database Schema
-- Database: leftover_food_sharing
-- Engine: InnoDB | Charset: utf8mb4
-- ============================================================================

CREATE DATABASE IF NOT EXISTS leftover_food_sharing
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE leftover_food_sharing;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS complaints;
DROP TABLE IF EXISTS feedback;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS donation_status_history;
DROP TABLE IF EXISTS pickup_assignments;
DROP TABLE IF EXISTS donation_matches;
DROP TABLE IF EXISTS food_donations;
DROP TABLE IF EXISTS volunteer_profiles;
DROP TABLE IF EXISTS ngo_profiles;
DROP TABLE IF EXISTS donor_profiles;
DROP TABLE IF EXISTS users;

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. users
-- ----------------------------------------------------------------------------
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    role VARCHAR(20) NOT NULL,
    address VARCHAR(300) DEFAULT NULL,
    city VARCHAR(80) DEFAULT NULL,
    latitude DECIMAL(10, 7) DEFAULT NULL,
    longitude DECIMAL(10, 7) DEFAULT NULL,
    profile_image VARCHAR(255) DEFAULT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    KEY idx_users_role (role),
    KEY idx_users_city (city),
    KEY idx_users_active (active),
    CONSTRAINT chk_users_role CHECK (role IN ('DONOR', 'NGO', 'VOLUNTEER', 'ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. donor_profiles
-- ----------------------------------------------------------------------------
CREATE TABLE donor_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    donor_type VARCHAR(30) NOT NULL DEFAULT 'HOUSEHOLD',
    organization_name VARCHAR(160) DEFAULT NULL,
    landmark VARCHAR(180) DEFAULT NULL,
    default_pickup_notes VARCHAR(400) DEFAULT NULL,
    total_donated_kg DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_donations_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_donor_user (user_id),
    CONSTRAINT fk_donor_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_donor_type CHECK (donor_type IN ('RESTAURANT', 'HOTEL', 'HOSTEL', 'EVENT_ORGANIZER', 'HOUSEHOLD', 'CATERING', 'OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. ngo_profiles
-- ----------------------------------------------------------------------------
CREATE TABLE ngo_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    organization_name VARCHAR(180) NOT NULL,
    registration_number VARCHAR(80) NOT NULL,
    contact_person VARCHAR(120) NOT NULL,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    verification_notes VARCHAR(400) DEFAULT NULL,
    verified_by BIGINT DEFAULT NULL,
    verified_at DATETIME DEFAULT NULL,
    daily_capacity_kg DECIMAL(10, 2) NOT NULL DEFAULT 50.00,
    current_available_capacity_kg DECIMAL(10, 2) NOT NULL DEFAULT 50.00,
    preferred_food_types VARCHAR(20) NOT NULL DEFAULT 'BOTH',
    preferred_categories VARCHAR(300) NOT NULL DEFAULT 'COOKED_MEAL,PACKAGED,BAKERY,FRUITS_VEGETABLES,DAIRY,GRAINS,BEVERAGES',
    operating_hours_start VARCHAR(10) NOT NULL DEFAULT '06:00',
    operating_hours_end VARCHAR(10) NOT NULL DEFAULT '22:00',
    accepting_donations TINYINT(1) NOT NULL DEFAULT 1,
    service_radius_km DECIMAL(6, 2) NOT NULL DEFAULT 25.00,
    beneficiaries_count INT NOT NULL DEFAULT 50,
    total_received_kg DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    mission_statement VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_ngo_user (user_id),
    UNIQUE KEY uk_ngo_reg_number (registration_number),
    KEY idx_ngo_verification (verification_status),
    KEY idx_ngo_accepting (accepting_donations),
    CONSTRAINT fk_ngo_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ngo_verified_by FOREIGN KEY (verified_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_ngo_verification CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    CONSTRAINT chk_ngo_food_types CHECK (preferred_food_types IN ('VEG', 'NON_VEG', 'BOTH'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. volunteer_profiles
-- ----------------------------------------------------------------------------
CREATE TABLE volunteer_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    vehicle_type VARCHAR(20) NOT NULL DEFAULT 'MOTORBIKE',
    vehicle_number VARCHAR(40) DEFAULT NULL,
    id_proof_type VARCHAR(40) DEFAULT NULL,
    id_proof_number VARCHAR(60) DEFAULT NULL,
    availability_status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    max_capacity_kg DECIMAL(8, 2) NOT NULL DEFAULT 25.00,
    assigned_ngo_id BIGINT DEFAULT NULL,
    completed_pickups_count INT NOT NULL DEFAULT 0,
    total_rescued_kg DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_volunteer_user (user_id),
    KEY idx_volunteer_availability (availability_status),
    CONSTRAINT fk_volunteer_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_volunteer_ngo FOREIGN KEY (assigned_ngo_id) REFERENCES ngo_profiles (id) ON DELETE SET NULL,
    CONSTRAINT chk_volunteer_vehicle CHECK (vehicle_type IN ('ON_FOOT', 'BICYCLE', 'MOTORBIKE', 'CAR', 'VAN')),
    CONSTRAINT chk_volunteer_availability CHECK (availability_status IN ('AVAILABLE', 'BUSY', 'OFFLINE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. food_donations
-- ----------------------------------------------------------------------------
CREATE TABLE food_donations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    donor_id BIGINT NOT NULL,
    accepted_ngo_id BIGINT DEFAULT NULL,
    food_name VARCHAR(180) NOT NULL,
    description VARCHAR(600) DEFAULT NULL,
    category VARCHAR(30) NOT NULL,
    food_type VARCHAR(15) NOT NULL,
    quantity_kg DECIMAL(8, 2) NOT NULL,
    estimated_meals INT NOT NULL,
    image_path VARCHAR(255) DEFAULT NULL,
    prepared_at DATETIME NOT NULL,
    pickup_deadline DATETIME NOT NULL,
    storage_condition VARCHAR(30) NOT NULL,
    handling_instructions VARCHAR(400) DEFAULT NULL,
    allergen_info VARCHAR(300) DEFAULT NULL,
    safety_declared_by_donor TINYINT(1) NOT NULL DEFAULT 0,
    pickup_address VARCHAR(300) NOT NULL,
    city VARCHAR(80) NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'POSTED',
    rejection_reason VARCHAR(400) DEFAULT NULL,
    cancellation_reason VARCHAR(400) DEFAULT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_donation_status (status),
    KEY idx_donation_deadline (pickup_deadline),
    KEY idx_donation_city (city),
    KEY idx_donation_category (category),
    KEY idx_donation_donor (donor_id),
    KEY idx_donation_ngo (accepted_ngo_id),
    KEY idx_donation_created (created_at),
    CONSTRAINT fk_donation_donor FOREIGN KEY (donor_id) REFERENCES donor_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_donation_ngo FOREIGN KEY (accepted_ngo_id) REFERENCES ngo_profiles (id) ON DELETE SET NULL,
    CONSTRAINT chk_donation_qty CHECK (quantity_kg > 0),
    CONSTRAINT chk_donation_food_type CHECK (food_type IN ('VEG', 'NON_VEG')),
    CONSTRAINT chk_donation_category CHECK (category IN ('COOKED_MEAL', 'PACKAGED', 'BAKERY', 'FRUITS_VEGETABLES', 'DAIRY', 'GRAINS', 'BEVERAGES')),
    CONSTRAINT chk_donation_storage CHECK (storage_condition IN ('HOT', 'REFRIGERATED', 'ROOM_TEMPERATURE', 'FROZEN')),
    CONSTRAINT chk_donation_status CHECK (status IN ('POSTED', 'UNDER_VALIDATION', 'MATCHED', 'ACCEPTED', 'VOLUNTEER_ASSIGNED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'COMPLETED', 'REJECTED', 'CANCELLED', 'EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. donation_matches
-- ----------------------------------------------------------------------------
CREATE TABLE donation_matches (
    id BIGINT NOT NULL AUTO_INCREMENT,
    donation_id BIGINT NOT NULL,
    ngo_id BIGINT NOT NULL,
    distance_km DECIMAL(8, 2) NOT NULL,
    distance_score DECIMAL(5, 2) NOT NULL,
    requirement_score DECIMAL(5, 2) NOT NULL,
    urgency_score DECIMAL(5, 2) NOT NULL,
    availability_score DECIMAL(5, 2) NOT NULL,
    compatibility_score DECIMAL(5, 2) NOT NULL,
    total_score DECIMAL(5, 2) NOT NULL,
    rank_order INT NOT NULL,
    match_status VARCHAR(20) NOT NULL DEFAULT 'RECOMMENDED',
    response_notes VARCHAR(400) DEFAULT NULL,
    responded_at DATETIME DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_match_donation_ngo (donation_id, ngo_id),
    KEY idx_match_ngo_status (ngo_id, match_status),
    KEY idx_match_donation_rank (donation_id, rank_order),
    CONSTRAINT fk_match_donation FOREIGN KEY (donation_id) REFERENCES food_donations (id) ON DELETE CASCADE,
    CONSTRAINT fk_match_ngo FOREIGN KEY (ngo_id) REFERENCES ngo_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_match_status CHECK (match_status IN ('RECOMMENDED', 'NOTIFIED', 'ACCEPTED', 'REJECTED', 'EXPIRED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. pickup_assignments
-- ----------------------------------------------------------------------------
CREATE TABLE pickup_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    donation_id BIGINT NOT NULL,
    ngo_id BIGINT NOT NULL,
    volunteer_id BIGINT NOT NULL,
    assignment_status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
    pickup_notes VARCHAR(400) DEFAULT NULL,
    delivery_notes VARCHAR(400) DEFAULT NULL,
    rejection_reason VARCHAR(300) DEFAULT NULL,
    assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at DATETIME DEFAULT NULL,
    picked_up_at DATETIME DEFAULT NULL,
    in_transit_at DATETIME DEFAULT NULL,
    delivered_at DATETIME DEFAULT NULL,
    completed_at DATETIME DEFAULT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_assignment_donation (donation_id),
    KEY idx_assignment_volunteer (volunteer_id),
    KEY idx_assignment_ngo (ngo_id),
    KEY idx_assignment_status (assignment_status),
    CONSTRAINT fk_assignment_donation FOREIGN KEY (donation_id) REFERENCES food_donations (id) ON DELETE CASCADE,
    CONSTRAINT fk_assignment_ngo FOREIGN KEY (ngo_id) REFERENCES ngo_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_assignment_volunteer FOREIGN KEY (volunteer_id) REFERENCES volunteer_profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_assignment_status CHECK (assignment_status IN ('ASSIGNED', 'ACCEPTED', 'REJECTED', 'PICKED_UP', 'IN_TRANSIT', 'DELIVERED', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 8. donation_status_history
-- ----------------------------------------------------------------------------
CREATE TABLE donation_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    donation_id BIGINT NOT NULL,
    from_status VARCHAR(25) DEFAULT NULL,
    to_status VARCHAR(25) NOT NULL,
    changed_by_user_id BIGINT DEFAULT NULL,
    changed_by_role VARCHAR(30) DEFAULT NULL,
    notes VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_history_donation (donation_id, created_at),
    CONSTRAINT fk_history_donation FOREIGN KEY (donation_id) REFERENCES food_donations (id) ON DELETE CASCADE,
    CONSTRAINT fk_history_user FOREIGN KEY (changed_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 9. notifications
-- ----------------------------------------------------------------------------
CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(25) NOT NULL DEFAULT 'INFO',
    reference_type VARCHAR(40) DEFAULT NULL,
    reference_id BIGINT DEFAULT NULL,
    link_url VARCHAR(255) DEFAULT NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_notifications_user_read (user_id, is_read, created_at),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 10. feedback
-- ----------------------------------------------------------------------------
CREATE TABLE feedback (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    donation_id BIGINT DEFAULT NULL,
    rating INT NOT NULL,
    subject VARCHAR(160) NOT NULL,
    comments VARCHAR(1000) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_feedback_user (user_id),
    KEY idx_feedback_donation (donation_id),
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_donation FOREIGN KEY (donation_id) REFERENCES food_donations (id) ON DELETE SET NULL,
    CONSTRAINT chk_feedback_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 11. complaints
-- ----------------------------------------------------------------------------
CREATE TABLE complaints (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    donation_id BIGINT DEFAULT NULL,
    against_user_id BIGINT DEFAULT NULL,
    category VARCHAR(30) NOT NULL,
    subject VARCHAR(160) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    admin_response VARCHAR(600) DEFAULT NULL,
    resolved_by BIGINT DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    resolved_at DATETIME DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_complaints_status (status),
    KEY idx_complaints_user (user_id),
    CONSTRAINT fk_complaints_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_complaints_donation FOREIGN KEY (donation_id) REFERENCES food_donations (id) ON DELETE SET NULL,
    CONSTRAINT fk_complaints_against FOREIGN KEY (against_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_complaints_resolved_by FOREIGN KEY (resolved_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_complaints_status CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED', 'DISMISSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
