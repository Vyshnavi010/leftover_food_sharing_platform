package com.foodsharing.repository;

import com.foodsharing.entity.DonorProfile;
import com.foodsharing.entity.FoodDonation;
import com.foodsharing.entity.NgoProfile;
import com.foodsharing.entity.enums.DonationStatus;
import com.foodsharing.entity.enums.FoodCategory;
import com.foodsharing.entity.enums.FoodType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FoodDonationRepository extends JpaRepository<FoodDonation, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM FoodDonation d WHERE d.id = :id")
    Optional<FoodDonation> findByIdForUpdate(@Param("id") Long id);

    List<FoodDonation> findByDonorOrderByCreatedAtDesc(DonorProfile donor);
    List<FoodDonation> findByAcceptedNgoOrderByUpdatedAtDesc(NgoProfile ngo);
    List<FoodDonation> findByStatusOrderByPickupDeadlineAsc(DonationStatus status);
    List<FoodDonation> findByStatusInOrderByPickupDeadlineAsc(Collection<DonationStatus> statuses);
    List<FoodDonation> findAllByOrderByCreatedAtDesc();

    @Query("SELECT d FROM FoodDonation d WHERE d.status IN :statuses AND d.pickupDeadline < :now")
    List<FoodDonation> findExpirablePastDeadline(@Param("statuses") Collection<DonationStatus> statuses,
                                                  @Param("now") LocalDateTime now);

    @Query("SELECT d FROM FoodDonation d WHERE " +
           "(:status IS NULL OR d.status = :status) AND " +
           "(:category IS NULL OR d.category = :category) AND " +
           "(:foodType IS NULL OR d.foodType = :foodType) AND " +
           "(:city IS NULL OR LOWER(d.city) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
           "(:query IS NULL OR LOWER(d.foodName) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(d.pickupAddress) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "ORDER BY d.createdAt DESC")
    List<FoodDonation> searchDonations(@Param("status") DonationStatus status,
                                       @Param("category") FoodCategory category,
                                       @Param("foodType") FoodType foodType,
                                       @Param("city") String city,
                                       @Param("query") String query);

    long countByStatus(DonationStatus status);
    long countByDonor(DonorProfile donor);
    long countByDonorAndStatus(DonorProfile donor, DonationStatus status);
    long countByAcceptedNgoAndStatusIn(NgoProfile ngo, Collection<DonationStatus> statuses);

    @Query("SELECT COALESCE(SUM(d.quantityKg), 0) FROM FoodDonation d WHERE d.status IN ('DELIVERED', 'COMPLETED')")
    BigDecimal sumRescuedKg();

    @Query("SELECT COALESCE(SUM(d.estimatedMeals), 0) FROM FoodDonation d WHERE d.status IN ('DELIVERED', 'COMPLETED')")
    Long sumRescuedMeals();

    @Query("SELECT COALESCE(SUM(d.quantityKg), 0) FROM FoodDonation d WHERE d.donor = :donor AND d.status NOT IN ('CANCELLED', 'REJECTED', 'EXPIRED')")
    BigDecimal sumActiveAndCompletedKgByDonor(@Param("donor") DonorProfile donor);

    @Query("SELECT COALESCE(SUM(d.quantityKg), 0) FROM FoodDonation d WHERE d.acceptedNgo = :ngo AND d.status IN ('DELIVERED', 'COMPLETED')")
    BigDecimal sumReceivedKgByNgo(@Param("ngo") NgoProfile ngo);

    @Query("SELECT d FROM FoodDonation d WHERE d.createdAt BETWEEN :start AND :end ORDER BY d.createdAt DESC")
    List<FoodDonation> findByCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
