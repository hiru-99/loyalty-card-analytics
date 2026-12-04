package com.shop.loyalty.purchase;

import com.shop.loyalty.purchase.PurchaseDtos.CheckoutRequest;
import com.shop.loyalty.purchase.PurchaseDtos.PurchaseResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PurchaseController {

    private final PurchaseService purchaseService;

    @PostMapping("/purchases")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse checkout(@Valid @RequestBody CheckoutRequest request) {
        return purchaseService.checkout(request);
    }

    @GetMapping("/customers/{customerId}/purchases")
    public List<PurchaseResponse> history(@PathVariable Long customerId,
                                          @RequestParam(defaultValue = "20") int limit) {
        return purchaseService.history(customerId, limit);
    }
}
