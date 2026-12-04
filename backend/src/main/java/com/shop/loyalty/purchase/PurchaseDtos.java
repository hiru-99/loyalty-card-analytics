package com.shop.loyalty.purchase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class PurchaseDtos {

    private PurchaseDtos() {
    }

    public record CheckoutItem(@NotNull Long productId, @Min(1) int quantity) {
    }

    public record CheckoutRequest(@NotBlank String cardNumber,
                                  String branch,
                                  @NotEmpty List<@Valid CheckoutItem> items) {
    }

    public record PurchaseItemResponse(Long productId, String productName, String brandName,
                                       int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        static PurchaseItemResponse of(PurchaseItem i) {
            return new PurchaseItemResponse(i.getProduct().getId(), i.getProduct().getName(),
                    i.getProduct().getBrand().getName(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal());
        }
    }

    public record PurchaseResponse(Long id, String cardNumber, String customerName, String branch,
                                   BigDecimal totalAmount, int pointsEarned, int pointsBalance,
                                   LocalDateTime purchasedAt, List<PurchaseItemResponse> items) {
        public static PurchaseResponse of(Purchase p) {
            return new PurchaseResponse(p.getId(), p.getCard().getCardNumber(),
                    p.getCard().getCustomer().getFullName(), p.getBranch(), p.getTotalAmount(),
                    p.getPointsEarned(), p.getCard().getPointsBalance(), p.getPurchasedAt(),
                    p.getItems().stream().map(PurchaseItemResponse::of).toList());
        }
    }
}
