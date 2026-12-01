package com.example.shop.customer;

import com.example.shop.dto.CustomerDto;
import com.example.shop.dto.RegistrationRequest;
import com.example.shop.event.CustomerCreatedEvent;
import com.example.shop.infra.EventPublisher;
import com.example.shop.infra.MailException;
import com.example.shop.infra.Mailer;
import com.example.shop.infra.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock CustomerRepository customerRepository;
    @Mock PasswordHasher passwordHasher;
    @Mock EventPublisher eventPublisher;
    @Mock Mailer mailer;

    private CustomerService service;

    @BeforeEach
    void setUp() {
        service = new CustomerService(customerRepository, passwordHasher, eventPublisher, mailer,
                new CustomerMapper(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void repositoryAssignsId(long id) {
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(id);
            return c;
        });
    }

    @Test
    void registersCustomerWithNormalisedEmailAndTrimmedName() {
        when(passwordHasher.hash("correct-horse-battery")).thenReturn("HASHED");
        repositoryAssignsId(42L);

        CustomerDto dto = service.registerCustomer(
                new RegistrationRequest("  Alice Smith ", "  Alice@Example.COM ", "correct-horse-battery", true));

        ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(saved.capture());
        Customer c = saved.getValue();
        assertEquals("Alice Smith", c.getFullName());
        assertEquals("alice@example.com", c.getEmail());
        assertEquals("HASHED", c.getPasswordHash());
        assertTrue(c.isMarketingOptIn());
        assertEquals(CustomerStatus.PENDING_VERIFICATION, c.getStatus());
        assertEquals(NOW, c.getCreatedAt());

        assertEquals(new CustomerDto(42L, "Alice Smith", "alice@example.com"), dto);
    }

    @Test
    void checksForDuplicatesUsingTheNormalisedEmail() {
        when(passwordHasher.hash(anyString())).thenReturn("HASHED");
        repositoryAssignsId(1L);

        service.registerCustomer(new RegistrationRequest("Bob", " BOB@Example.com", "long-enough-password", false));

        verify(customerRepository).existsByEmail("bob@example.com");
    }

    @Test
    void publishesEventThenSendsWelcomeEmailAfterSaving() {
        when(passwordHasher.hash(anyString())).thenReturn("HASHED");
        repositoryAssignsId(7L);

        service.registerCustomer(new RegistrationRequest("Carol Jones", "carol@example.com", "long-enough-password", false));

        InOrder order = inOrder(customerRepository, eventPublisher, mailer);
        order.verify(customerRepository).save(any(Customer.class));
        order.verify(eventPublisher).publish(new CustomerCreatedEvent(7L, "carol@example.com", NOW));
        order.verify(mailer).send(eq("carol@example.com"), eq("Welcome to the shop"), contains("Hi Carol,"));
    }

    @Test
    void rejectsDuplicateEmailWithoutSavingOrPublishing() {
        when(customerRepository.existsByEmail("dave@example.com")).thenReturn(true);

        DuplicateEmailException ex = assertThrows(DuplicateEmailException.class, () ->
                service.registerCustomer(new RegistrationRequest("Dave", "Dave@Example.com", "long-enough-password", false)));

        assertEquals("Email already registered: dave@example.com", ex.getMessage());
        verify(customerRepository, never()).save(any());
        verifyNoInteractions(passwordHasher, eventPublisher, mailer);
    }

    @Test
    void mailFailureDoesNotFailTheRegistration() {
        when(passwordHasher.hash(anyString())).thenReturn("HASHED");
        repositoryAssignsId(9L);
        doThrow(new MailException("SMTP down")).when(mailer).send(anyString(), anyString(), anyString());

        CustomerDto dto = service.registerCustomer(
                new RegistrationRequest("Erin", "erin@example.com", "long-enough-password", false));

        assertEquals(9L, dto.getId());
        verify(eventPublisher).publish(any(CustomerCreatedEvent.class));
    }

    @Test
    void rejectsNullRequest() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.registerCustomer(null));
        assertEquals("Request must not be null", ex.getMessage());
    }

    static Stream<Arguments> invalidRequests() {
        String longName = "x".repeat(101);
        return Stream.of(
                Arguments.of(new RegistrationRequest(null, "a@b.com", "long-enough-password", false), "Full name is required"),
                Arguments.of(new RegistrationRequest("   ", "a@b.com", "long-enough-password", false), "Full name is required"),
                Arguments.of(new RegistrationRequest(longName, "a@b.com", "long-enough-password", false), "Full name must be at most 100 characters"),
                Arguments.of(new RegistrationRequest("Fay", null, "long-enough-password", false), "A valid email is required"),
                Arguments.of(new RegistrationRequest("Fay", "not-an-email", "long-enough-password", false), "A valid email is required"),
                Arguments.of(new RegistrationRequest("Fay", "fay@example.com", null, false), "Password must be at least 12 characters"),
                Arguments.of(new RegistrationRequest("Fay", "fay@example.com", "short", false), "Password must be at least 12 characters"));
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsInvalidRequestsWithTheSameMessages(RegistrationRequest request, String message) {
        ValidationException ex = assertThrows(ValidationException.class, () -> service.registerCustomer(request));
        assertEquals(message, ex.getMessage());
        verifyNoInteractions(customerRepository, eventPublisher, mailer);
    }

    @Test
    void validatesTheTrimmedNameLength() {
        when(passwordHasher.hash(anyString())).thenReturn("HASHED");
        repositoryAssignsId(3L);
        String paddedName = "  " + "y".repeat(100) + "  ";

        CustomerDto dto = service.registerCustomer(
                new RegistrationRequest(paddedName, "gus@example.com", "long-enough-password", false));

        assertFalse(dto.getFullName().startsWith(" "));
    }
}
