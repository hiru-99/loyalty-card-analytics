package com.shop.loyalty.purchase;

import com.shop.loyalty.customer.LoyaltyCard;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase")
@Getter
@Setter
@NoArgsConstructor
public class Purchase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id")
    private LoyaltyCard card;

    private String branch;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private int pointsEarned;

    @Column(nullable = false)
    private LocalDateTime purchasedAt;

    @OneToMany(mappedBy = "purchase", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseItem> items = new ArrayList<>();

    public Purchase(LoyaltyCard card, String branch, LocalDateTime purchasedAt) {
        this.card = card;
        this.branch = branch;
        this.purchasedAt = purchasedAt;
    }

    public void addItem(PurchaseItem item) {
        item.setPurchase(this);
        items.add(item);
        totalAmount = totalAmount.add(item.getLineTotal());
    }
}
