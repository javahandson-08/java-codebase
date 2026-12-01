package com.example.shop.dto;

import com.example.shop.customer.CustomerMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DtoTest {

    @Test
    void customerDtoHasValueEquality() {
        assertEquals(new CustomerDto(1L, "Ann", "ann@example.com"), new CustomerDto(1L, "Ann", "ann@example.com"));
        assertNotEquals(new CustomerDto(1L, "Ann", "ann@example.com"), new CustomerDto(2L, "Ann", "ann@example.com"));
    }

    @Test
    void mapperFormatsAddress() {
        AddressDto address = new AddressDto("1 High Street", "Leeds", "LS1 1AA");
        assertEquals("1 High Street, Leeds LS1 1AA", new CustomerMapper().formatAddress(address));
    }

    @Test
    void moneyIsAlwaysScaledToTwoDecimals() {
        MoneyDto money = new MoneyDto(new BigDecimal("10.005"), "GBP");
        assertEquals(new BigDecimal("10.00"), money.getAmount());
        assertEquals("10.00 GBP", money.toString());
    }

    @Test
    void moneyAddsOnlySameCurrency() {
        MoneyDto total = new MoneyDto(new BigDecimal("1.10"), "GBP").plus(new MoneyDto(new BigDecimal("2.25"), "GBP"));
        assertEquals(new MoneyDto(new BigDecimal("3.35"), "GBP"), total);
        assertThrows(IllegalArgumentException.class,
                () -> total.plus(new MoneyDto(BigDecimal.ONE, "EUR")));
    }

    @Test
    void registrationRequestEquality() {
        assertEquals(new RegistrationRequest("A", "a@b.com", "pw-123456789", true),
                new RegistrationRequest("A", "a@b.com", "pw-123456789", true));
    }
}
