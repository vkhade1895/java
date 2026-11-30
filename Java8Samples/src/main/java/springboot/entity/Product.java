package springboot.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * A product, and the owning side of all three relationships: many-to-one with Category,
 * one-to-one with ProductDetails, and many-to-many with Tag.
 *
 * <p>Keywords: @Entity, @ManyToOne, @OneToOne, @ManyToMany, @JoinColumn, @JoinTable, owning
 * side, foreign key, FetchType.LAZY, cascade, orphanRemoval, optimistic locking, @Version,
 * enums with @Enumerated, @PrePersist, @PreUpdate, @Index.
 *
 * <p>First written: 2026-11-26.
 */
// The tables Hibernate creates for this class (with spring.jpa.hibernate.ddl-auto=update):
//   products(id, name, price, stock, status, version, created_at, updated_at,
//            category_id -> categories.id, details_id -> product_details.id)
//   product_tags(product_id -> products.id, tag_id -> tags.id)   the join table
//
// "Owning side" = the side whose field controls the foreign key. Only changes on the owning
// side are saved. The other side has mappedBy and is only a second view of the same data.
@Entity
@Table(name = "products", indexes = @Index(name = "idx_products_name", columnList = "name"))
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    // BigDecimal for money (a double can't store 0.10 exactly).
    // precision = 10 digits in total, scale = 2 after the point: up to 99,999,999.99
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    // STRING saves the name ("ACTIVE"). The default, ORDINAL, saves the position (0, 1), which
    // silently breaks the old rows if someone adds or reorders the enum values.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ACTIVE;

    // Optimistic locking: every UPDATE adds "WHERE version = ?" and adds 1 to the version.
    // If another transaction saved the row first, the version no longer matches and the update
    // fails (GlobalExceptionHandler answers 409). In this API it only catches two saves at the
    // same moment: the client doesn't send the version back, so a PUT based on an old copy still
    // wins. A real API makes the client send the version (or an If-Match header) and compares.
    @Version
    private Long version;

    // Set by onCreate and onUpdate below. updatable = false: never changed by an UPDATE.
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    // MANY-TO-ONE, the owning side: many products belong to one category.
    // @JoinColumn: the foreign key column products.category_id (NOT NULL).
    // FetchType.LAZY: load the category only when it is used. The default for @ManyToOne
    // and @OneToOne is EAGER, which loads it every time, so always write LAZY.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    // ONE-TO-ONE, one-way: each product has its own details row.
    // The foreign key products.details_id is UNIQUE, so two products can't share one row.
    // cascade = ALL: saving or deleting the product also saves or deletes its details.
    // orphanRemoval = true: replacing the details deletes the old row, so no orphans are left.
    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "details_id", unique = true)
    private ProductDetails details;

    // MANY-TO-MANY, the owning side: a product has many tags, and a tag is on many products.
    // It needs a third table, the join table product_tags(product_id, tag_id).
    // A Set, not a List: to remove one tag from a List, Hibernate deletes all the product's
    // rows from the join table and inserts the rest again.
    // No cascade: tags are shared, so deleting a product must not delete its tags. (Never use
    // CascadeType.REMOVE on @ManyToMany.)
    @ManyToMany
    @JoinTable(name = "product_tags",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new HashSet<>();

    // equals and hashCode are not overridden: Hibernate gives one object per row inside a
    // transaction, so the default (same object) is correct here. Tag shows the other way.

    protected Product() {
    }

    public Product(String name, BigDecimal price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    // JPA lifecycle callbacks: Hibernate calls them just before the INSERT and before each
    // UPDATE. (Other ways: Hibernate's @CreationTimestamp, or Spring Data's @CreatedDate.)
    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    // Helper methods for the two-way many-to-many: change both sides together
    public void addTag(Tag tag) {
        tags.add(tag);
        tag.addProduct(this);
    }

    public void removeTag(Tag tag) {
        tags.remove(tag);
        tag.removeProduct(this);
    }

    // Changes only the tags that differ. Each add or remove also changes the tag's own list of
    // products (the other side), and that loads the whole list from the database.
    public void replaceTags(Set<Tag> newTags) {
        for (Tag tag : Set.copyOf(tags)) {      // a copy, because removeTag() changes tags
            if (!newTags.contains(tag)) {
                removeTag(tag);
            }
        }
        for (Tag tag : newTags) {
            if (!tags.contains(tag)) {
                addTag(tag);
            }
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public void setStatus(ProductStatus status) {
        this.status = status;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Category getCategory() {
        return category;
    }

    // Package-private: use Category.addProduct, which also updates the category's list
    void setCategory(Category category) {
        this.category = category;
    }

    public ProductDetails getDetails() {
        return details;
    }

    public void setDetails(ProductDetails details) {
        this.details = details;
    }

    public Set<Tag> getTags() {
        return Collections.unmodifiableSet(tags);
    }
}
