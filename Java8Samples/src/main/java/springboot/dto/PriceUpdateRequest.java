package springboot.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * The JSON body for PATCH /api/products/{id}/price: change only the price.
 *
 * <p>Keywords: DTO, PATCH, partial update, Bean Validation.
 *
 * <p>First written: 2026-11-26.
 *
 * @param price the new price: required, more than 0
 */
public record PriceUpdateRequest(
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal price) {
}
