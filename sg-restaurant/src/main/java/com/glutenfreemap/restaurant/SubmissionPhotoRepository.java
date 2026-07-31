package com.glutenfreemap.restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
interface SubmissionPhotoRepository extends JpaRepository<SubmissionPhoto, Long> { long countBySubmission(RestaurantSubmission submission); List<SubmissionPhoto> findBySubmission(RestaurantSubmission submission); }
