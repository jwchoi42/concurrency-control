package edu.concurrency.product;

import lombok.*;
import jakarta.persistence.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private int stockQuantity = 0;

    @Version
    private Long version;

    public static Product newProduct() {
        return new Product();
    }

    public void fill(int quantity) {
        this.stockQuantity += quantity;
    }

    public void take(int quantity) {
        this.stockQuantity -= quantity;
    }
}
