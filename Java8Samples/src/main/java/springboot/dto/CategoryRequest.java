package springboot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The JSON body to create a category.
 *
 * <p>Keywords: DTO, record, @NotBlank, @Size.
 *
 * <p>First written: 2026-11-26.
 *
 * @param name required, at most 50 characters, and not used by another category
 */
public record CategoryRequest(@NotBlank @Size(max = 50) String name) {
}
