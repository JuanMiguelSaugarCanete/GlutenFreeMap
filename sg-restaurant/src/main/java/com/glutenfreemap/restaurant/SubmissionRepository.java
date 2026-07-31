package com.glutenfreemap.restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
interface SubmissionRepository extends JpaRepository<RestaurantSubmission, UUID> { List<RestaurantSubmission> findByStatus(SubmissionStatus status); List<RestaurantSubmission> findByStatusOrderByCreatedAtDesc(SubmissionStatus status); List<RestaurantSubmission> findByStatusAndDeactivatedFalse(SubmissionStatus status); }
