package com.shop.loyalty.customer;

import com.shop.loyalty.common.NotFoundException;
import com.shop.loyalty.customer.CustomerDtos.CreateCustomerRequest;
import com.shop.loyalty.customer.CustomerDtos.CustomerResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CustomerRepository customerRepository;
    private final LoyaltyCardRepository cardRepository;

    @Transactional(readOnly = true)
    public List<CustomerResponse> findAll() {
        return customerRepository.findAllByOrderByFirstNameAscLastNameAsc().stream()
                .map(CustomerResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        return CustomerResponse.of(getCustomer(id));
    }

    @Transactional(readOnly = true)
    public CustomerResponse findByCardNumber(String cardNumber) {
        return CustomerResponse.of(getCard(cardNumber).getCustomer());
    }

    /** Registers a customer and issues a new loyalty card. */
    @Transactional
    public CustomerResponse register(CreateCustomerRequest request) {
        if (customerRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("A customer with this email already exists");
        }
        Customer customer = new Customer(request.firstName().trim(), request.lastName().trim(),
                request.email().trim().toLowerCase(), request.phone());
        if (request.emailOptIn() != null) {
            customer.setEmailOptIn(request.emailOptIn());
        }
        customer.attachCard(new LoyaltyCard(generateCardNumber()));
        return CustomerResponse.of(customerRepository.save(customer));
    }

    public Customer getCustomer(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new NotFoundException("Customer", id));
    }

    public LoyaltyCard getCard(String cardNumber) {
        return cardRepository.findByCardNumber(cardNumber.trim())
                .orElseThrow(() -> new NotFoundException("Loyalty card", cardNumber));
    }

    public String generateCardNumber() {
        String number;
        do {
            number = "LC" + String.format("%010d", RANDOM.nextLong(10_000_000_000L));
        } while (cardRepository.existsByCardNumber(number));
        return number;
    }
}
