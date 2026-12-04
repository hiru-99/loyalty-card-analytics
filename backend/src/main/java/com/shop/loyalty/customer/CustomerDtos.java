package com.shop.loyalty.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

public final class CustomerDtos {

    private CustomerDtos() {
    }

    public record CustomerResponse(Long id, String firstName, String lastName, String fullName, String email,
                                   String phone, boolean emailOptIn, LocalDateTime createdAt,
                                   String cardNumber, int pointsBalance, String cardStatus) {
        public static CustomerResponse of(Customer c) {
            LoyaltyCard card = c.getCard();
            return new CustomerResponse(c.getId(), c.getFirstName(), c.getLastName(), c.getFullName(),
                    c.getEmail(), c.getPhone(), c.isEmailOptIn(), c.getCreatedAt(),
                    card == null ? null : card.getCardNumber(),
                    card == null ? 0 : card.getPointsBalance(),
                    card == null ? null : card.getStatus().name());
        }
    }

    public record CreateCustomerRequest(@NotBlank String firstName,
                                        @NotBlank String lastName,
                                        @NotBlank @Email String email,
                                        String phone,
                                        Boolean emailOptIn) {
    }
}
