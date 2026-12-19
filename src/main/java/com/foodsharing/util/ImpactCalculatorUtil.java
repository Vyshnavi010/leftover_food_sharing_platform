package com.foodsharing.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculates estimated meals, CO2 emission savings, and water footprint savings.
 */
@Component
public class ImpactCalculatorUtil {

    @Value("${app.meals-per-kg:2.5}")
    private double mealsPerKg;

    @Value("${app.co2-saved-per-kg:2.5}")
    private double co2SavedPerKg;

    @Value("${app.water-saved-liters-per-kg:1000}")
    private double waterSavedLitersPerKg;

    public int estimateMeals(BigDecimal quantityKg) {
        if (quantityKg == null || quantityKg.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(quantityKg.doubleValue() * mealsPerKg));
    }

    public BigDecimal estimateCo2SavedKg(BigDecimal quantityKg) {
        if (quantityKg == null || quantityKg.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return quantityKg.multiply(BigDecimal.valueOf(co2SavedPerKg)).setScale(1, RoundingMode.HALF_UP);
    }

    public long estimateWaterSavedLiters(BigDecimal quantityKg) {
        if (quantityKg == null || quantityKg.compareTo(BigDecimal.ZERO) <= 0) {
            return 0L;
        }
        return Math.round(quantityKg.doubleValue() * waterSavedLitersPerKg);
    }
}
