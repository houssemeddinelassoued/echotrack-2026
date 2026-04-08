package com.ecotrack.carbon.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Value Object representing the result of a carbon footprint calculation.
 *
 * <p>All values are expressed in kgCO2e, rounded to {@value #OUTPUT_SCALE} decimal places.
 * This record is immutable and safe for concurrent use.</p>
 *
 * @param manufacturingKgCO2e carbon footprint from asset manufacturing
 * @param usageKgCO2e         carbon footprint from energy usage over the calculation period
 * @param totalKgCO2e         sum of manufacturing and usage footprints
 * @param calculationDate     date when the calculation was performed
 * @param strategyUsed        identifier of the emission factor strategy applied
 */
public record CarbonFootprint(
        BigDecimal manufacturingKgCO2e,
        BigDecimal usageKgCO2e,
        BigDecimal totalKgCO2e,
        LocalDate calculationDate,
        String strategyUsed
) {

    /** Number of decimal places for output values. */
    public static final int OUTPUT_SCALE = 2;

    /**
     * Creates a validated and rounded {@code CarbonFootprint}.
     *
     * @throws IllegalArgumentException if any numeric value is null or negative
     */
    public CarbonFootprint {
        Objects.requireNonNull(manufacturingKgCO2e, "Manufacturing kgCO2e must not be null");
        Objects.requireNonNull(usageKgCO2e, "Usage kgCO2e must not be null");
        Objects.requireNonNull(totalKgCO2e, "Total kgCO2e must not be null");
        Objects.requireNonNull(calculationDate, "Calculation date must not be null");
        Objects.requireNonNull(strategyUsed, "Strategy identifier must not be null");

        if (manufacturingKgCO2e.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Manufacturing kgCO2e must be >= 0");
        }
        if (usageKgCO2e.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Usage kgCO2e must be >= 0");
        }

        manufacturingKgCO2e = manufacturingKgCO2e.setScale(OUTPUT_SCALE, RoundingMode.HALF_UP);
        usageKgCO2e = usageKgCO2e.setScale(OUTPUT_SCALE, RoundingMode.HALF_UP);
        totalKgCO2e = totalKgCO2e.setScale(OUTPUT_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Factory method that computes the total automatically from manufacturing and usage values.
     *
     * @param manufacturingKgCO2e manufacturing footprint in kgCO2e
     * @param usageKgCO2e         usage footprint in kgCO2e
     * @param calculationDate     date of the calculation
     * @param strategyUsed        identifier of the strategy applied
     * @return a new {@code CarbonFootprint} with total = manufacturing + usage
     */
    public static CarbonFootprint of(BigDecimal manufacturingKgCO2e,
                                     BigDecimal usageKgCO2e,
                                     LocalDate calculationDate,
                                     String strategyUsed) {
        BigDecimal total = manufacturingKgCO2e.add(usageKgCO2e);
        return new CarbonFootprint(manufacturingKgCO2e, usageKgCO2e, total, calculationDate, strategyUsed);
    }
}
