package com.ecotrack.carbon.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Value Object encapsulating all inputs required for a carbon footprint calculation.
 *
 * <p>Groups asset metadata, consumption records and company context into a single
 * immutable request processed by the {@code CarbonCalculationEngine}.</p>
 *
 * @param assetId                     unique identifier of the asset
 * @param assetTypeLabel              asset type label (e.g. "SERVER", "LAPTOP", "MONITOR")
 * @param manufacturingCarbonFootprint manufacturing footprint in kgCO2e carried by the asset type
 * @param companyId                   owning company identifier (tenant isolation)
 * @param countryCode                 ISO country code of the company, determines emission factor
 * @param dailyConsumptions           list of daily energy consumption entries (date + kWh)
 */
public record CarbonCalculationRequest(
        UUID assetId,
        String assetTypeLabel,
        BigDecimal manufacturingCarbonFootprint,
        UUID companyId,
        String countryCode,
        List<DailyConsumptionEntry> dailyConsumptions
) {

    /**
     * Creates a validated {@code CarbonCalculationRequest}.
     *
     * @throws NullPointerException     if any required field is null
     * @throws IllegalArgumentException if manufacturing footprint is negative or consumptions empty
     */
    public CarbonCalculationRequest {
        Objects.requireNonNull(assetId, "Asset ID must not be null");
        Objects.requireNonNull(assetTypeLabel, "Asset type label must not be null");
        Objects.requireNonNull(manufacturingCarbonFootprint, "Manufacturing carbon footprint must not be null");
        Objects.requireNonNull(companyId, "Company ID must not be null");
        Objects.requireNonNull(countryCode, "Country code must not be null");
        Objects.requireNonNull(dailyConsumptions, "Daily consumptions list must not be null");

        if (manufacturingCarbonFootprint.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Manufacturing carbon footprint must be >= 0");
        }
        if (countryCode.isBlank()) {
            throw new IllegalArgumentException("Country code must not be blank");
        }
        dailyConsumptions = List.copyOf(dailyConsumptions);
    }

    /**
     * Represents a single daily energy consumption entry for an asset.
     *
     * @param logDate   the date of the consumption record
     * @param energyKwh energy consumed in kWh, must be >= 0
     */
    public record DailyConsumptionEntry(LocalDate logDate, BigDecimal energyKwh) {

        /**
         * Creates a validated {@code DailyConsumptionEntry}.
         *
         * @throws NullPointerException     if any field is null
         * @throws IllegalArgumentException if energy is negative
         */
        public DailyConsumptionEntry {
            Objects.requireNonNull(logDate, "Log date must not be null");
            Objects.requireNonNull(energyKwh, "Energy kWh must not be null");
            if (energyKwh.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Energy kWh must be >= 0, got: " + energyKwh);
            }
        }
    }
}
