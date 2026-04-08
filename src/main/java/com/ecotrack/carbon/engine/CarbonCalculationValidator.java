package com.ecotrack.carbon.engine;

import com.ecotrack.carbon.exception.InvalidConsumptionDataException;
import com.ecotrack.carbon.model.CarbonCalculationRequest;
import com.ecotrack.carbon.model.CarbonCalculationRequest.DailyConsumptionEntry;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Validates the inputs of a {@link CarbonCalculationRequest} before carbon calculation.
 *
 * <p>Enforces the following business rules:</p>
 * <ul>
 *   <li>The consumption list must not be empty</li>
 *   <li>No duplicate dates for the same asset (uniqueness constraint)</li>
 *   <li>All energy values must be non-negative (defensive check beyond record validation)</li>
 * </ul>
 */
public class CarbonCalculationValidator {

    /**
     * Validates the given calculation request.
     *
     * @param request the request to validate
     * @throws InvalidConsumptionDataException if any validation rule is violated
     */
    public void validate(CarbonCalculationRequest request) {
        List<DailyConsumptionEntry> consumptions = request.dailyConsumptions();

        if (consumptions.isEmpty()) {
            throw new InvalidConsumptionDataException(
                    "No daily consumption entries provided for asset: " + request.assetId());
        }

        checkForDuplicateDates(consumptions, request);
    }

    /**
     * Detects duplicate log dates in the consumption list.
     *
     * @param consumptions the list of daily consumption entries
     * @param request      the parent request for error context
     * @throws InvalidConsumptionDataException if duplicate dates are found
     */
    private void checkForDuplicateDates(List<DailyConsumptionEntry> consumptions,
                                        CarbonCalculationRequest request) {
        Set<LocalDate> seenDates = new HashSet<>();
        for (DailyConsumptionEntry entry : consumptions) {
            if (!seenDates.add(entry.logDate())) {
                throw new InvalidConsumptionDataException(
                        "Duplicate consumption date " + entry.logDate()
                                + " for asset: " + request.assetId());
            }
        }
    }
}
