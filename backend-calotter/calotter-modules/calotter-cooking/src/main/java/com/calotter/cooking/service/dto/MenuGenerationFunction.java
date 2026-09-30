package com.calotter.cooking.service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Structured output schema for Spring AI function calling.
 * Keeps menu-generation JSON typed so the prompt does not need format instructions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MenuGenerationFunction {
    

    @JsonProperty(required = true)
    private List<MenuOption> menus;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MenuOption {

        @JsonProperty(required = true)
        private Integer menuId;
        

        @JsonProperty(required = true)
        private List<RecipeOption> recipes;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecipeOption {
        // No extra description: field name `title` is sufficient
        @JsonProperty(required = true)
        private String title;
        
        // No extra description for shortDescription
        private String shortDescription;
        
        // No extra description for servings
        @JsonProperty(required = true)
        private Integer servings;
        
        // No extra description: field name `cookingTimeMin` is sufficient
        @JsonProperty(required = true)
        private Integer cookingTimeMin;
        
        // Short description: enum values only
        @JsonPropertyDescription("easy, medium, or hard")
        @JsonProperty(required = true)
        private String difficulty;
        
        @JsonPropertyDescription("Cooking category: STIR_FRY_PAN_FRY (stir-fry/pan-fry), STEAM_BOIL (steam/boil), BRAISE_STEW (braise/stew), COLD_SALAD (cold salad), SOUP (soup), ROAST_BAKE (roast/bake)")
        @JsonProperty(required = true)
        private String category;
        
        @JsonPropertyDescription("Nutrition estimate for the entire recipe")
        @JsonProperty(required = true)
        private NutritionEstimateOption nutritionEstimate;
        
        // No extra description: field name `ingredients` is sufficient
        @JsonProperty(required = true)
        private List<IngredientOption> ingredients;
        
        // No extra description: field name `steps` is sufficient
        @JsonProperty(required = true)
        private List<StepOption> steps;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NutritionEstimateOption {
        // No extra description: field name `calories` is sufficient
        @JsonProperty(required = true)
        private Double calories;
        
        // No extra description: field name `proteinG` is sufficient
        @JsonProperty(required = true)
        private Double proteinG;
        
        // No extra description: field name `fatG` is sufficient
        @JsonProperty(required = true)
        private Double fatG;
        
        // No extra description: field name `carbsG` is sufficient
        @JsonProperty(required = true)
        private Double carbsG;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IngredientOption {
        // No extra description: field name `name` is sufficient
        @JsonProperty(required = true)
        private String name;
        
        // No extra description: field name `amountValue` is sufficient
        @JsonProperty(required = true)
        private Double amountValue;
        
        // Short description: unit examples only
        @JsonPropertyDescription("g, ml, pcs, etc")
        @JsonProperty(required = true)
        private String amountUnit;
        
        // No extra description: field name `isOptional` is sufficient
        private Boolean isOptional = false;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepOption {
        // No extra description: field name `stepNumber` is sufficient
        @JsonProperty(required = true)
        private Integer stepNumber;
        
        // No extra description: field name `instruction` is sufficient
        @JsonProperty(required = true)
        private String instruction;
        
        // No extra description: field name `stepTimeMin` is sufficient
        private Integer stepTimeMin;
    }
}

