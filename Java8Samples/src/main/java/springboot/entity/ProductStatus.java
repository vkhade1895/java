package springboot.entity;

/**
 * The state of a product. Product saves it as text ("ACTIVE") with
 * {@code @Enumerated(EnumType.STRING)}.
 *
 * <p>Keywords: enum, @Enumerated, EnumType.STRING vs EnumType.ORDINAL.
 *
 * <p>First written: 2026-11-26.
 */
public enum ProductStatus {
    ACTIVE,
    DISCONTINUED
}
