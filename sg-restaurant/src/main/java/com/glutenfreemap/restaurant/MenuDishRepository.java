package com.glutenfreemap.restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
interface MenuDishRepository extends JpaRepository<MenuDish, Long> { void deleteBySubmission(RestaurantSubmission submission); List<MenuDish> findBySubmissionIn(Collection<RestaurantSubmission> submissions); List<MenuDish> findBySubmissionId(UUID submissionId); }
