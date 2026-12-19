package com.foodsharing.repository;

import com.foodsharing.entity.Feedback;
import com.foodsharing.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findAllByOrderByCreatedAtDesc();
    List<Feedback> findByUserOrderByCreatedAtDesc(User user);
}
