package com.calotter.inventory.service;

import com.calotter.common.core.domain.entity.StandardIngredient;
import com.calotter.common.core.domain.entity.StandardSpice;
import com.calotter.common.core.domain.entity.StandardUtensil;
import com.calotter.inventory.controller.dto.*;
import com.calotter.inventory.domain.entity.HouseholdSpice;
import com.calotter.inventory.domain.entity.HouseholdUtensil;
import com.calotter.inventory.domain.entity.Ingredient;
import com.calotter.inventory.domain.entity.LeftoverDish;
import com.calotter.inventory.repository.*;
import com.calotter.common.core.repository.StandardIngredientRepository;
import com.calotter.user.domain.entity.Household;
import com.calotter.user.repository.HouseholdRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Inventory service
 */
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final IngredientRepository ingredientRepository;
    private final HouseholdSpiceRepository spiceRepository;
    private final HouseholdUtensilRepository utensilRepository;
    private final LeftoverDishRepository leftoverRepository;
    private final StandardIngredientRepository standardIngredientRepository;
    private final StandardSpiceRepository standardSpiceRepository;
    private final StandardUtensilRepository standardUtensilRepository;
    private final HouseholdRepository householdRepository;
    private final UnitValidationService unitValidationService; // Unit validation

    // ==================== Ingredients ====================

    /**
     * Create an ingredient
     */
    @Transactional
    public IngredientResponse createIngredient(IngredientRequest request) {
        if (request.getStandardIngredientId() == null) {
            throw new IllegalArgumentException("Standard ingredient ID is required");
        }
        
        // Validate that the unit is allowed for this standard ingredient
        if (request.getUnit() != null) {
            unitValidationService.validateUnit(request.getStandardIngredientId(), request.getUnit());
        }
        
        Household household = householdRepository.findById(request.getHouseholdId())
                .orElseThrow(() -> new IllegalArgumentException("Household not found"));
        
        StandardIngredient standardIngredient = standardIngredientRepository.findById(request.getStandardIngredientId())
                .orElseThrow(() -> new IllegalArgumentException("Standard ingredient not found"));

        Ingredient ingredient = new Ingredient();
        ingredient.setHousehold(household);
        ingredient.setMetadata(standardIngredient);
        ingredient.setQuantity(request.getQuantity());
        ingredient.setUnit(request.getUnit());
        ingredient.setExpirationDate(request.getExpirationDate());
        ingredient.setLocation(request.getLocation());

        ingredient = ingredientRepository.save(ingredient);
        return toIngredientResponse(ingredient);
    }

    /**
     * Update an ingredient
     */
    @Transactional
    public IngredientResponse updateIngredient(Long id, IngredientRequest request) {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ingredient not found"));

        Long standardIngredientId = request.getStandardIngredientId() != null 
            ? request.getStandardIngredientId() 
            : ingredient.getMetadata().getId();

        if (request.getStandardIngredientId() != null) {
            StandardIngredient standardIngredient = standardIngredientRepository.findById(request.getStandardIngredientId())
                    .orElseThrow(() -> new IllegalArgumentException("Standard ingredient not found"));
            ingredient.setMetadata(standardIngredient);
        }

        // If the unit is being updated, validate it against the current standard ingredient
        if (request.getUnit() != null) {
            unitValidationService.validateUnit(standardIngredientId, request.getUnit());
        }

        if (request.getQuantity() != null) {
            ingredient.setQuantity(request.getQuantity());
        }
        if (request.getUnit() != null) {
            ingredient.setUnit(request.getUnit());
        }
        if (request.getExpirationDate() != null) {
            ingredient.setExpirationDate(request.getExpirationDate());
        }
        if (request.getLocation() != null) {
            ingredient.setLocation(request.getLocation());
        }

        ingredient = ingredientRepository.save(ingredient);
        return toIngredientResponse(ingredient);
    }

    /**
     * Get ingredient details
     */
    public IngredientResponse getIngredient(Long id) {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ingredient not found"));
        return toIngredientResponse(ingredient);
    }

    /**
     * List all ingredients for a household
     */
    public List<IngredientResponse> getIngredientsByHousehold(Long householdId) {
        List<Ingredient> ingredients = ingredientRepository.findByHouseholdId(householdId);
        return ingredients.stream()
                .map(this::toIngredientResponse)
                .collect(Collectors.toList());
    }

    /**
     * Delete an ingredient
     */
    @Transactional
    public void deleteIngredient(Long id) {
        if (!ingredientRepository.existsById(id)) {
            throw new IllegalArgumentException("Ingredient not found");
        }
        ingredientRepository.deleteById(id);
    }

    /**
     * Deduct ingredient stock (used by the cooking module)
     */
    @Transactional
    public void deductIngredient(Long id, Double amount) {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ingredient not found"));
        
        if (ingredient.getQuantity() < amount) {
            throw new IllegalArgumentException("Insufficient stock");
        }
        
        ingredient.setQuantity(ingredient.getQuantity() - amount);
        ingredientRepository.save(ingredient);
    }

    // ==================== Spices ====================

    /**
     * Create a spice
     */
    @Transactional
    public SpiceResponse createSpice(SpiceRequest request) {
        Household household = householdRepository.findById(request.getHouseholdId())
                .orElseThrow(() -> new IllegalArgumentException("Household not found"));
        
        StandardSpice standardSpice = standardSpiceRepository.findById(request.getStandardSpiceId())
                .orElseThrow(() -> new IllegalArgumentException("Standard spice not found"));

        HouseholdSpice spice = new HouseholdSpice();
        spice.setHousehold(household);
        spice.setMetadata(standardSpice);
        spice.setIsAvailable(request.getIsAvailable());
        spice.setRemark(request.getRemark());

        spice = spiceRepository.save(spice);
        return toSpiceResponse(spice);
    }

    /**
     * Update a spice
     */
    @Transactional
    public SpiceResponse updateSpice(Long id, SpiceRequest request) {
        HouseholdSpice spice = spiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Spice not found"));

        if (request.getStandardSpiceId() != null) {
            StandardSpice standardSpice = standardSpiceRepository.findById(request.getStandardSpiceId())
                    .orElseThrow(() -> new IllegalArgumentException("Standard spice not found"));
            spice.setMetadata(standardSpice);
        }

        if (request.getIsAvailable() != null) {
            spice.setIsAvailable(request.getIsAvailable());
        }
        if (request.getRemark() != null) {
            spice.setRemark(request.getRemark());
        }

        spice = spiceRepository.save(spice);
        return toSpiceResponse(spice);
    }

    /**
     * Get spice details
     */
    public SpiceResponse getSpice(Long id) {
        HouseholdSpice spice = spiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Spice not found"));
        return toSpiceResponse(spice);
    }

    /**
     * List all spices for a household
     */
    public List<SpiceResponse> getSpicesByHousehold(Long householdId) {
        List<HouseholdSpice> spices = spiceRepository.findByHouseholdId(householdId);
        return spices.stream()
                .map(this::toSpiceResponse)
                .collect(Collectors.toList());
    }

    /**
     * Delete a spice
     */
    @Transactional
    public void deleteSpice(Long id) {
        if (!spiceRepository.existsById(id)) {
            throw new IllegalArgumentException("Spice not found");
        }
        spiceRepository.deleteById(id);
    }

    /**
     * Toggle spice availability
     */
    @Transactional
    public SpiceResponse toggleSpiceAvailability(Long id) {
        HouseholdSpice spice = spiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Spice not found"));
        
        // Flip availability: true -> false, false/null -> true
        Boolean currentAvailability = spice.getIsAvailable();
        spice.setIsAvailable(currentAvailability == null || !currentAvailability);
        
        spice = spiceRepository.save(spice);
        return toSpiceResponse(spice);
    }

    // ==================== Utensils ====================

    /**
     * Create a utensil
     */
    @Transactional
    public UtensilResponse createUtensil(UtensilRequest request) {
        Household household = householdRepository.findById(request.getHouseholdId())
                .orElseThrow(() -> new IllegalArgumentException("Household not found"));
        
        StandardUtensil standardUtensil = standardUtensilRepository.findById(request.getStandardUtensilId())
                .orElseThrow(() -> new IllegalArgumentException("Standard utensil not found"));

        HouseholdUtensil utensil = new HouseholdUtensil();
        utensil.setHousehold(household);
        utensil.setMetadata(standardUtensil);
        utensil.setIsAvailable(request.getIsAvailable());
        utensil.setRemark(request.getRemark());

        utensil = utensilRepository.save(utensil);
        return toUtensilResponse(utensil);
    }

    /**
     * Update a utensil
     */
    @Transactional
    public UtensilResponse updateUtensil(Long id, UtensilRequest request) {
        HouseholdUtensil utensil = utensilRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Utensil not found"));

        if (request.getStandardUtensilId() != null) {
            StandardUtensil standardUtensil = standardUtensilRepository.findById(request.getStandardUtensilId())
                    .orElseThrow(() -> new IllegalArgumentException("Standard utensil not found"));
            utensil.setMetadata(standardUtensil);
        }

        if (request.getIsAvailable() != null) {
            utensil.setIsAvailable(request.getIsAvailable());
        }
        if (request.getRemark() != null) {
            utensil.setRemark(request.getRemark());
        }

        utensil = utensilRepository.save(utensil);
        return toUtensilResponse(utensil);
    }

    /**
     * Get utensil details
     */
    public UtensilResponse getUtensil(Long id) {
        HouseholdUtensil utensil = utensilRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Utensil not found"));
        return toUtensilResponse(utensil);
    }

    /**
     * List all utensils for a household
     */
    public List<UtensilResponse> getUtensilsByHousehold(Long householdId) {
        List<HouseholdUtensil> utensils = utensilRepository.findByHouseholdId(householdId);
        return utensils.stream()
                .map(this::toUtensilResponse)
                .collect(Collectors.toList());
    }

    /**
     * Delete a utensil
     */
    @Transactional
    public void deleteUtensil(Long id) {
        if (!utensilRepository.existsById(id)) {
            throw new IllegalArgumentException("Utensil not found");
        }
        utensilRepository.deleteById(id);
    }

    /**
     * Toggle utensil availability
     */
    @Transactional
    public UtensilResponse toggleUtensilAvailability(Long id) {
        HouseholdUtensil utensil = utensilRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Utensil not found"));
        
        // Flip availability: true -> false, false/null -> true
        Boolean currentAvailability = utensil.getIsAvailable();
        utensil.setIsAvailable(currentAvailability == null || !currentAvailability);
        
        utensil = utensilRepository.save(utensil);
        return toUtensilResponse(utensil);
    }

    // ==================== Leftovers ====================

    /**
     * Create a leftover dish
     */
    @Transactional
    public LeftoverResponse createLeftover(LeftoverRequest request) {
        Household household = householdRepository.findById(request.getHouseholdId())
                .orElseThrow(() -> new IllegalArgumentException("Household not found"));

        LeftoverDish leftover = new LeftoverDish();
        leftover.setHousehold(household);
        leftover.setOriginalDishId(request.getOriginalDishId());
        leftover.setCurrentQuantityGram(request.getCurrentQuantityGram());
        // On manual create, initial weight equals current weight
        leftover.setInitialQuantityGram(request.getCurrentQuantityGram());
        leftover.setProducedTime(request.getProducedTime());

        leftover = leftoverRepository.save(leftover);
        return toLeftoverResponse(leftover);
    }

    /**
     * Update a leftover dish
     */
    @Transactional
    public LeftoverResponse updateLeftover(Long id, LeftoverRequest request) {
        LeftoverDish leftover = leftoverRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Leftover dish not found"));

        if (request.getOriginalDishId() != null) {
            leftover.setOriginalDishId(request.getOriginalDishId());
        }
        if (request.getCurrentQuantityGram() != null) {
            leftover.setCurrentQuantityGram(request.getCurrentQuantityGram());
        }
        if (request.getProducedTime() != null) {
            leftover.setProducedTime(request.getProducedTime());
        }

        leftover = leftoverRepository.save(leftover);
        return toLeftoverResponse(leftover);
    }

    /**
     * Get leftover details
     */
    public LeftoverResponse getLeftover(Long id) {
        LeftoverDish leftover = leftoverRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Leftover dish not found"));
        
        return LeftoverResponse.builder()
                .id(leftover.getId())
                .householdId(leftover.getHousehold().getId())
                .originalDishId(leftover.getOriginalDishId())
                .dishName(leftover.getDishName()) // From snapshot
                .coverImage(leftover.getCoverImage()) // From snapshot
                .category(leftover.getCategory()) // Cooking-category snapshot
                .currentQuantityGram(leftover.getCurrentQuantityGram())
                .producedTime(leftover.getProducedTime())
                .caloriesPer100g(leftover.getCaloriesPer100g()) // From snapshot
                .build();
    }

    /**
     * List all leftovers for a household
     */
    public List<LeftoverResponse> getLeftoversByHousehold(Long householdId) {
        List<LeftoverDish> leftovers = leftoverRepository.findByHouseholdId(householdId);
        return leftovers.stream()
                .map(leftover -> LeftoverResponse.builder()
                        .id(leftover.getId())
                        .householdId(leftover.getHousehold().getId())
                        .originalDishId(leftover.getOriginalDishId())
                        .dishName(leftover.getDishName()) // From snapshot
                        .coverImage(leftover.getCoverImage()) // From snapshot
                        .category(leftover.getCategory()) // Cooking-category snapshot
                        .currentQuantityGram(leftover.getCurrentQuantityGram())
                        .producedTime(leftover.getProducedTime())
                        .caloriesPer100g(leftover.getCaloriesPer100g()) // From snapshot
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Delete a leftover dish
     */
    @Transactional
    public void deleteLeftover(Long id) {
        if (!leftoverRepository.existsById(id)) {
            throw new IllegalArgumentException("Leftover dish not found");
        }
        leftoverRepository.deleteById(id);
    }

    /**
     * Partial update of a leftover: reduce quantity by a consumed percentage.
     *
     * @param id leftover dish ID
     * @param consumedPercentage consumed percent (0–100), e.g. 30.0 means 30% consumed
     * @return updated leftover response
     */
    @Transactional
    public LeftoverResponse patchLeftover(Long id, java.math.BigDecimal consumedPercentage) {
        LeftoverDish leftover = leftoverRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Leftover dish not found"));
        
        // Require a valid initial weight
        if (leftover.getInitialQuantityGram() == null || leftover.getInitialQuantityGram() <= 0) {
            throw new IllegalArgumentException("Invalid initial weight; cannot compute consumption");
        }
        
        // consumedPercentage must be in [0, 100]
        if (consumedPercentage.compareTo(java.math.BigDecimal.ZERO) < 0 ||
                consumedPercentage.compareTo(java.math.BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Consumed percentage must be between 0 and 100");
        }
        
        Integer totalWeightGram = leftover.getInitialQuantityGram();
        
        // Grams consumed: consumedPercentage is a percent (e.g. 30.0 = 30%)
        java.math.BigDecimal consumedGrams = java.math.BigDecimal.valueOf(totalWeightGram)
                .multiply(consumedPercentage)
                .divide(java.math.BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
        
        // Remaining weight: currentQuantityGram minus grams consumed
        int newQuantity = leftover.getCurrentQuantityGram() - consumedGrams.intValue();
        
        if (newQuantity < 0) {
            throw new IllegalArgumentException(
                String.format("Remaining weight cannot be negative after consumption. Current remaining: %dg, attempted consumption: %dg", 
                    leftover.getCurrentQuantityGram(), consumedGrams.intValue()));
        }
        
        leftover.setCurrentQuantityGram(newQuantity);
        leftover = leftoverRepository.save(leftover);
        
        return getLeftover(id);
    }

    // ==================== DTO mapping ====================

    private IngredientResponse toIngredientResponse(Ingredient ingredient) {
        return IngredientResponse.builder()
                .id(ingredient.getId())
                .householdId(ingredient.getHousehold().getId())
                .standardIngredientId(ingredient.getMetadata().getId())
                .standardIngredientName(ingredient.getMetadata().getName())
                .category(ingredient.getMetadata().getCategory())
                .quantity(ingredient.getQuantity())
                .unit(ingredient.getUnit())
                .expirationDate(ingredient.getExpirationDate())
                .location(ingredient.getLocation())
                .build();
    }

    private SpiceResponse toSpiceResponse(HouseholdSpice spice) {
        return SpiceResponse.builder()
                .id(spice.getId())
                .householdId(spice.getHousehold().getId())
                .standardSpiceId(spice.getMetadata().getId())
                .standardSpiceName(spice.getMetadata().getName())
                .isAvailable(spice.getIsAvailable())
                .remark(spice.getRemark())
                .build();
    }

    private UtensilResponse toUtensilResponse(HouseholdUtensil utensil) {
        return UtensilResponse.builder()
                .id(utensil.getId())
                .householdId(utensil.getHousehold().getId())
                .standardUtensilId(utensil.getMetadata().getId())
                .standardUtensilName(utensil.getMetadata().getName())
                .isAvailable(utensil.getIsAvailable())
                .remark(utensil.getRemark())
                .build();
    }

    /**
     * Map LeftoverDish to LeftoverResponse (deprecated; use getLeftover or getLeftoversByHousehold).
     *
     * @deprecated Does not include dish snapshot fields; use the service-layer getters instead.
     */
    @Deprecated
    private LeftoverResponse toLeftoverResponse(LeftoverDish leftover) {
        return LeftoverResponse.builder()
                .id(leftover.getId())
                .householdId(leftover.getHousehold().getId())
                .originalDishId(leftover.getOriginalDishId())
                .dishName(null) // Loaded via service getters
                .coverImage(null) // Loaded via service getters
                .currentQuantityGram(leftover.getCurrentQuantityGram())
                .producedTime(leftover.getProducedTime())
                .caloriesPer100g(null) // Loaded via service getters
                .build();
    }

    // ==================== Standard catalog queries ====================

    /**
     * Find a standard ingredient by exact name
     */
    public StandardIngredient findStandardIngredientByName(String name) {
        return standardIngredientRepository.findByName(name)
                .orElseThrow(() -> new IllegalArgumentException("Standard ingredient not found: " + name));
    }

    /**
     * Search standard ingredients by name (case-insensitive contains)
     */
    public List<StandardIngredient> searchStandardIngredientsByName(String name) {
        return standardIngredientRepository.findByNameContainingIgnoreCase(name);
    }

    /**
     * List all standard ingredients
     */
    public List<StandardIngredient> getAllStandardIngredients() {
        return standardIngredientRepository.findAll();
    }

    /**
     * List all standard utensils
     */
    public List<com.calotter.common.core.domain.entity.StandardUtensil> getAllStandardUtensils() {
        return standardUtensilRepository.findAll();
    }

    /**
     * List all standard spices
     */
    public List<com.calotter.common.core.domain.entity.StandardSpice> getAllStandardSpices() {
        return standardSpiceRepository.findAll();
    }

    /**
     * Allowed units for a standard ingredient.
     * @param standardIngredientId standard ingredient ID
     * @return list of allowed units
     */
    public List<String> getAllowedUnits(Long standardIngredientId) {
        return unitValidationService.getAllowedUnits(standardIngredientId);
    }
}
