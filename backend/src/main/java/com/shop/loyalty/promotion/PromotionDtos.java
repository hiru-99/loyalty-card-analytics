package com.shop.loyalty.promotion;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class PromotionDtos {

    private PromotionDtos() {
    }

    public record PromotionRequest(@NotBlank @Size(max = 150) String title,
                                   @Size(max = 500) String description,
                                   @NotNull Promotion.DiscountType discountType,
                                   @NotNull @DecimalMin("0.01") BigDecimal discountValue,
                                   @NotNull Promotion.TargetType targetType,
                                   @NotNull Long targetId,
                                   @NotNull LocalDate startDate,
                                   @NotNull LocalDate endDate) {
    }

    public record PromotionResponse(Long id, String title, String description,
                                    Promotion.DiscountType discountType, BigDecimal discountValue,
                                    String discountLabel, Promotion.TargetType targetType,
                                    Long targetId, String targetName,
                                    LocalDate startDate, LocalDate endDate, boolean active,
                                    long notifiedCustomers) {
        public static PromotionResponse of(Promotion p, long notifiedCustomers) {
            return new PromotionResponse(p.getId(), p.getTitle(), p.getDescription(), p.getDiscountType(),
                    p.getDiscountValue(), p.getDiscountLabel(), p.getTargetType(), p.getTargetId(),
                    p.getTargetName(), p.getStartDate(), p.getEndDate(), p.isActiveOn(LocalDate.now()),
                    notifiedCustomers);
        }
    }

    /** An active promotion that is relevant to a particular customer, with the reason why. */
    public record OfferResponse(PromotionResponse promotion, int timesBought, String reason) {
    }
}
