package springboot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A product category, like "Books". One category has many products: the one-to-many side of
 * the two-way (bidirectional) relationship with Product.
 *
 * <p>Keywords: @Entity, @Table, @Id, @GeneratedValue, @Column, @OneToMany, mappedBy, inverse
 * side, bidirectional relationship, helper method.
 *
 * <p>First written: 2026-11-26.
 */
@Entity                       // a class whose objects are saved as rows in a database table
@Table(name = "categories")   // the table name (without it, the table would be "category")
public class Category {

    // The primary key. IDENTITY: the database creates the number (an auto-increment column).
    // Another choice is SEQUENCE, which lets Hibernate insert rows in batches.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @Column sets the column rules: NOT NULL, UNIQUE and VARCHAR(50)
    @Column(nullable = false, unique = true, length = 50)
    private String name;

    // ONE-TO-MANY, the inverse side: one category has many products.
    // mappedBy = "category" means: the Product.category field owns this relationship. The
    // foreign key (products.category_id) is in the products table, and this list is only
    // another view of it. Changing only this list saves nothing: set Product.category too.
    // No cascade: deleting a category must not delete its products.
    // Lazy by default: the products are loaded only when you use this list.
    @OneToMany(mappedBy = "category")
    private List<Product> products = new ArrayList<>();

    // JPA needs a constructor with no arguments, to create the object when it reads a row.
    // It can be protected, so our own code still has to use the constructor below.
    protected Category() {
    }

    public Category(String name) {
        this.name = name;
    }

    // Helper method: always change a two-way relationship on both sides, so the objects in
    // memory match the database. It also takes the product out of its old category's list.
    public void addProduct(Product product) {
        Category oldCategory = product.getCategory();
        if (oldCategory != null) {
            oldCategory.removeProduct(product);
        }
        products.add(product);
        product.setCategory(this);
    }

    // Only changes the list. The product must get its new category in the same transaction,
    // because products.category_id can't be null.
    void removeProduct(Product product) {
        products.remove(product);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Read-only view: other code must use addProduct, so both sides stay in sync
    public List<Product> getProducts() {
        return Collections.unmodifiableList(products);
    }
}
