package com.ecotrack.carbon.engine;

import com.ecotrack.carbon.exception.CarbonCalculationException;
import com.ecotrack.carbon.model.CarbonCalculationRequest;
import com.ecotrack.carbon.model.CarbonCalculationRequest.DailyConsumptionEntry;
import com.ecotrack.carbon.model.CarbonFootprint;
import com.ecotrack.carbon.model.EmissionFactor;
import com.ecotrack.carbon.strategy.EmissionFactorStrategy;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Core engine responsible for computing the carbon footprint of an asset.
 *
 * <p>The engine is composed of:</p>
 * <ul>
 *   <li>An {@link EmissionFactorStrategy} — resolves the emission factor for the asset's country</li>
 *   <li>A {@link CarbonCalculationValidator} — validates inputs before calculation</li>
 * </ul>
 *
 * <p><b>Calculation formula:</b></p>
 * <pre>
 *   manufacturing = AssetType.manufacturingCarbonFootprint
 *   usage         = SUM( dailyConsumption.energyKwh * emissionFactor.value )
 *   total         = manufacturing + usage
 * </pre>
 *
 * <p>All intermediate calculations use {@link MathContext#DECIMAL64} precision.
 * Final output is rounded to 2 decimal places (HALF_UP).</p>
 */
public class CarbonCalculationEngine {

    /** Precision for intermediate calculations. */
    private static final MathContext CALC_PRECISION = MathContext.DECIMAL64;

    private final EmissionFactorStrategy strategy;
    private final CarbonCalculationValidator validator;

    /**
     * Constructs a new engine with the given strategy and validator.
     *
     * @param strategy  the emission factor strategy to use
     * @param validator the input validator
     */
    public CarbonCalculationEngine(EmissionFactorStrategy strategy,
                                   CarbonCalculationValidator validator) {
        this.strategy = Objects.requireNonNull(strategy, "Strategy must not be null");
        this.validator = Objects.requireNonNull(validator, "Validator must not be null");
    }

    /**
     * Calculates the carbon footprint for the given request.
     *
     * <p>Steps:</p>
     * <ol>
     *   <li>Validate the request (no duplicates, valid data)</li>
     *   <li>Resolve the emission factor for the company's country</li>
     *   <li>Compute manufacturing footprint from the asset type</li>
     *   <li>Compute usage footprint: sum of (energyKwh * emissionFactor) per day</li>
     *   <li>Return immutable {@link CarbonFootprint} result</li>
     * </ol>
     *
     * @param request the calculation request containing asset, consumption and company data
     * @return the computed carbon footprint
     * @throws CarbonCalculationException if validation fails or emission factor is missing
     */
    public CarbonFootprint calculate(CarbonCalculationRequest request) {
        validator.validate(request);

        EmissionFactor emissionFactor = strategy.getEmissionFactor(request.countryCode());

        BigDecimal manufacturingKgCO2e = request.manufacturingCarbonFootprint();

        BigDecimal usageKgCO2e = computeUsageFootprint(request, emissionFactor);

        return CarbonFootprint.of(
                manufacturingKgCO2e,
                usageKgCO2e,
                LocalDate.now(),
                strategy.getDescription()
        );
    }

    /**
     * Computes the total usage carbon footprint across all daily consumption entries.
     *
     * <p>For each entry: {@code energyKwh * emissionFactor.value()}.
     * Uses DECIMAL64 precision for intermediate sums.</p>
     *
     * @param request        the calculation request
     * @param emissionFactor the resolved emission factor
     * @return total usage footprint in kgCO2e
     */
    private BigDecimal computeUsageFootprint(CarbonCalculationRequest request,
                                             EmissionFactor emissionFactor) {
        BigDecimal totalUsage = BigDecimal.ZERO;
        for (DailyConsumptionEntry entry : request.dailyConsumptions()) {
            BigDecimal dailyCarbon = entry.energyKwh()
                    .multiply(emissionFactor.value(), CALC_PRECISION);
            totalUsage = totalUsage.add(dailyCarbon, CALC_PRECISION);
        }
        return totalUsage.setScale(CarbonFootprint.OUTPUT_SCALE, RoundingMode.HALF_UP);
    }
}
