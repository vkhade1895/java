package springboot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Extra information about one product, kept in its own table. Product points to it with a
 * one-to-one relationship.
 *
 * <p>Keywords: @Entity, @OneToOne target, one-way (unidirectional) relationship, separate
 * table for optional or large data.
 *
 * <p>First written: 2026-11-26.
 */
@Entity
@Table(name = "product_details")
public class ProductDetails {

    // Why a separate table and not two more columns in products? It keeps the products table
    // small when the details are large or not always needed, and LAZY loading means the
    // details are read only when you use them.
    //
    // There is no "product" field here: the relationship is one-way (unidirectional), because
    // we always start from the product. For two-way, you would add
    //   @OneToOne(mappedBy = "details") private Product product;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 1000)
    private String description;

    @Column(length = 100)
    private String manufacturer;

    protected ProductDetails() {
    }

    public ProductDetails(String description, String manufacturer) {
        this.description = description;
        this.manufacturer = manufacturer;
    }

    public Long getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public String getManufacturer() {
        return manufacturer;
    }
}
