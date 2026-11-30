package springboot.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;
import springboot.entity.ProductStatus;

/**
 * The JSON body to create (POST) or replace (PUT) a product, with the rules each field must
 * follow. The controller checks them with @Valid.
 *
 * <p>Keywords: DTO, record, Bean Validation, @NotBlank, @NotNull, @Positive, @PositiveOrZero,
 * size and digit limits with @Size and @Digits, container element constraints.
 *
 * <p>First written: 2026-11-26.
 *
 * @param name         required, at most 100 characters
 * @param price        required, more than 0, at most 8 digits before the point and 2 after
 * @param stock        required, 0 or more
 * @param categoryId   required: the id of an existing category
 * @param status       optional: null means ACTIVE
 * @param description  optional, saved in ProductDetails
 * @param manufacturer optional, saved in ProductDetails
 * @param tags         optional tag names, like ["sale", "new"]
 */
// A DTO (data transfer object) is what the API sends and receives. The entity stays inside the
// app, so the API doesn't change when the table changes, and clients can't set id or version.
//
// @NotNull vs @NotBlank: @NotNull only rejects null; @NotBlank (for text) also rejects "" and
// "   ". Integer, not int, for stock: an int can't be null, so a missing stock would fail while
// the JSON is read, with no field name. With Integer, @NotNull reports "stock: must not be null".
public record ProductRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal price,
        @NotNull @PositiveOrZero Integer stock,
        @NotNull Long categoryId,
        ProductStatus status,
        @Size(max = 1000) String description,
        @Size(max = 100) String manufacturer,
        Set<@NotBlank @Size(max = 30) String> tags) {
    // "Set<@NotBlank String>" checks every name inside the set (a container element constraint)
}
