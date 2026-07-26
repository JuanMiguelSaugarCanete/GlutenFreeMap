package com.glutenfreemap.restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
interface MenuDishRepository extends JpaRepository<MenuDish, Long> { void deleteBySubmission(RestaurantSubmission submission); }
