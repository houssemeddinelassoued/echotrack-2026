package com.ecotrack.carbon.service;

import com.ecotrack.carbon.engine.CarbonCalculationEngine;
import com.ecotrack.carbon.engine.CarbonCalculationValidator;
import com.ecotrack.carbon.factory.EmissionFactorStrategyFactory;
import com.ecotrack.carbon.model.CarbonCalculationRequest;
import com.ecotrack.carbon.model.CarbonFootprint;
import com.ecotrack.carbon.strategy.EmissionFactorStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Application-level service orchestrating carbon footprint calculations.
 *
 * <p>This service acts as the entry point for the carbon module. It:</p>
 * <ol>
 *   <li>Resolves the appropriate {@link EmissionFactorStrategy} via the factory</li>
 *   <li>Constructs and delegates to the {@link CarbonCalculationEngine}</li>
 *   <li>Returns the computed {@link CarbonFootprint}</li>
 * </ol>
 *
 * <p>In a full application, this service would also handle persistence of results
 * and enforce tenant isolation via the company ID.</p>
 */
public class CarbonCalculationService {

    /** Logger instance for audit trail and security events. */
    private static final Logger LOGGER = LoggerFactory.getLogger(CarbonCalculationService.class);

    private final EmissionFactorStrategyFactory strategyFactory;
    private final CarbonCalculationValidator validator;

    /**
     * Constructs the service with the required dependencies.
     *
     * @param strategyFactory factory to resolve emission factor strategies by country
     * @param validator       validator for calculation requests
     */
    public CarbonCalculationService(EmissionFactorStrategyFactory strategyFactory,
                                    CarbonCalculationValidator validator) {
        this.strategyFactory = Objects.requireNonNull(strategyFactory, "Strategy factory must not be null");
        this.validator = Objects.requireNonNull(validator, "Validator must not be null");
    }

    /**
     * Computes the carbon footprint for the given calculation request.
     *
     * <p>The appropriate emission factor strategy is resolved from the request's country code.
     * A dedicated {@link CarbonCalculationEngine} is created per invocation with the resolved
     * strategy, ensuring thread safety and strategy isolation.</p>
     *
     * @param request the calculation request, must belong to a single company (tenant)
     * @return the computed carbon footprint
     * @throws com.ecotrack.carbon.exception.CarbonCalculationException on validation or calculation failure
     */
    public CarbonFootprint calculateFootprint(CarbonCalculationRequest request) {
        Objects.requireNonNull(request, "Calculation request must not be null");

        EmissionFactorStrategy strategy = strategyFactory.getStrategy(request.countryCode());

        CarbonCalculationEngine engine = new CarbonCalculationEngine(strategy, validator);

        return engine.calculate(request);
    }

    /**
     * Computes the carbon footprint and associates it with the requesting company.
     *
     * <p>This method adds tenant context to the calculation result for downstream
     * persistence or aggregation. In a production setup, the company ID would be
     * validated against the authenticated tenant.</p>
     *
     * @param companyId the company performing the calculation (tenant identifier)
     * @param request   the calculation request
     * @return the computed carbon footprint
     * @throws SecurityException if tenant mismatch is detected
     */
    public CarbonFootprint calculateFootprintForCompany(UUID companyId,
                                                        CarbonCalculationRequest request) {
        Objects.requireNonNull(companyId, "Company ID must not be null");
        
        if (!companyId.equals(request.companyId())) {
            // 🔒 LOG SECURITY EVENT - Potential tenant isolation violation
            LOGGER.warn(
                "⚠️  SECURITY INCIDENT: Tenant isolation violation attempt detected | " +
                "requested_company={} | actual_company={} | asset_id={} | timestamp={}",
                companyId,
                request.companyId(),
                request.assetId(),
                Instant.now()
            );
            
            throw new SecurityException(
                "Tenant mismatch: requested company does not match request company");
        }
        
        // 🔓 LOG SUCCESSFUL AUTHORIZATION
        LOGGER.debug("Footprint calculation authorized for company: {} | asset_id: {}",
            companyId,
            request.assetId()
        );
        
        return calculateFootprint(request);
    }
}
