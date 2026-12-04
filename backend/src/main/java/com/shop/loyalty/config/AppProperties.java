package com.shop.loyalty.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/** Settings under {@code app.*}. Every value has a default, so application.yml only overrides. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(@DefaultValue Mail mail,
                            @DefaultValue Preferences preferences,
                            @DefaultValue Seed seed,
                            @DefaultValue Cors cors) {

    /**
     * @param enabled when false, emails are only logged (no SMTP needed)
     */
    public record Mail(@DefaultValue("false") boolean enabled,
                       @DefaultValue("no-reply@loyalty.local") String from) {
    }

    /**
     * @param windowDays   look-back window for building buying profiles
     * @param minPurchases how many times a customer must have bought something to be notified
     */
    public record Preferences(@DefaultValue("180") int windowDays,
                              @DefaultValue("3") int minPurchases) {
    }

    /**
     * @param enabled generate demo data into an empty database on startup
     */
    public record Seed(@DefaultValue("true") boolean enabled) {
    }

    public record Cors(@DefaultValue("http://localhost:5173") List<String> allowedOrigins) {
    }
}
