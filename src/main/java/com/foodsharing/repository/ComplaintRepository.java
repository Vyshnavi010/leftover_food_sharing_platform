package com.foodsharing.repository;

import com.foodsharing.entity.Complaint;
import com.foodsharing.entity.User;
import com.foodsharing.entity.enums.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findAllByOrderByCreatedAtDesc();
    List<Complaint> findByUserOrderByCreatedAtDesc(User user);
    List<Complaint> findByStatusOrderByCreatedAtDesc(ComplaintStatus status);
    long countByStatusIn(List<ComplaintStatus> statuses);
}
