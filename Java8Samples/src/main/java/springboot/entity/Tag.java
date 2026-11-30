package springboot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * A label like "sale" or "bestseller". A product has many tags and a tag is on many
 * products: the inverse side of the many-to-many relationship with Product.
 *
 * <p>Keywords: @ManyToMany, mappedBy, inverse side, join table, equals and hashCode for
 * entities, business key.
 *
 * <p>First written: 2026-11-26.
 */
@Entity
@Table(name = "tags")
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String name;

    // MANY-TO-MANY, the inverse side. mappedBy = "tags": Product.tags owns the relationship,
    // so Product decides what goes into the join table product_tags. This set is only the
    // other view of the same rows. Lazy by default.
    @ManyToMany(mappedBy = "tags")
    private Set<Product> products = new HashSet<>();

    protected Tag() {
    }

    public Tag(String name) {
        this.name = name;
    }

    // Package-private: only Product.addTag and Product.removeTag call these, so both sides
    // always change together
    void addProduct(Product product) {
        products.add(product);
    }

    void removeProduct(Product product) {
        products.remove(product);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<Product> getProducts() {
        return Collections.unmodifiableSet(products);
    }

    // Tags live in a Set (Product.tags), so equals and hashCode matter. They use the name: a
    // unique "business key" that never changes. Don't use the generated id: it is null before
    // the save, so the hashCode would change after the save and the Set would lose the tag.
    // getName() instead of other.name, because "other" can be a Hibernate proxy: a stand-in
    // subclass whose own fields stay empty, and which passes each method call to the real object.
    @Override
    public boolean equals(Object other) {
        return other instanceof Tag tag && name.equals(tag.getName());
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}
