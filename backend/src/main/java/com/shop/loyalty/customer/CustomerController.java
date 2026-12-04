package com.shop.loyalty.customer;

import com.shop.loyalty.customer.CustomerDtos.CreateCustomerRequest;
import com.shop.loyalty.customer.CustomerDtos.CustomerResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping("/customers")
    public List<CustomerResponse> list() {
        return customerService.findAll();
    }

    @GetMapping("/customers/{id}")
    public CustomerResponse get(@PathVariable Long id) {
        return customerService.findById(id);
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse register(@Valid @RequestBody CreateCustomerRequest request) {
        return customerService.register(request);
    }

    /** Card lookup, as a POS would do after scanning the loyalty card. */
    @GetMapping("/cards/{cardNumber}")
    public CustomerResponse byCard(@PathVariable String cardNumber) {
        return customerService.findByCardNumber(cardNumber);
    }
}
