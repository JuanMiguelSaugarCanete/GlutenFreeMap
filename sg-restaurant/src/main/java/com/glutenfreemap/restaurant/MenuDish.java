package com.glutenfreemap.restaurant;

import jakarta.persistence.*;

@Entity
@Table(name = "menu_dishes")
class MenuDish {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "submission_id") private RestaurantSubmission submission;
    @Column(nullable = false) private String name;
    private String description;
    @Column(columnDefinition = "TEXT") private String ingredients;
    private String allergens;
    private String containsGluten;
    private String crossContaminationRisk;
    @Column(columnDefinition = "TEXT") private String observations;
    protected MenuDish() {}
    MenuDish(RestaurantSubmission submission, DishRequest dish) { this.submission=submission; name=dish.name(); description=dish.description(); ingredients=dish.ingredients(); allergens=dish.allergens(); containsGluten=dish.containsGluten(); crossContaminationRisk=dish.crossContaminationRisk(); observations=dish.observations(); }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getIngredients() { return ingredients; }
    public String getAllergens() { return allergens; }
    public String getContainsGluten() { return containsGluten; }
    public String getCrossContaminationRisk() { return crossContaminationRisk; }
    public String getObservations() { return observations; }
    public RestaurantSubmission getSubmission() { return submission; }
}
