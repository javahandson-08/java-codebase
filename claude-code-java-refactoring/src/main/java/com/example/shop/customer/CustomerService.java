package com.example.shop.customer;

import com.example.shop.dto.CustomerDto;
import com.example.shop.dto.RegistrationRequest;
import com.example.shop.event.CustomerCreatedEvent;
import com.example.shop.infra.EventPublisher;
import com.example.shop.infra.MailException;
import com.example.shop.infra.Mailer;
import com.example.shop.infra.PasswordHasher;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.logging.Logger;

public class CustomerService {

    private static final Logger log = Logger.getLogger(CustomerService.class.getName());

    private final CustomerRepository customerRepository;
    private final PasswordHasher passwordHasher;
    private final EventPublisher eventPublisher;
    private final Mailer mailer;
    private final CustomerMapper customerMapper;
    private final Clock clock;

    public CustomerService(CustomerRepository customerRepository,
                           PasswordHasher passwordHasher,
                           EventPublisher eventPublisher,
                           Mailer mailer,
                           CustomerMapper customerMapper,
                           Clock clock) {
        this.customerRepository = customerRepository;
        this.passwordHasher = passwordHasher;
        this.eventPublisher = eventPublisher;
        this.mailer = mailer;
        this.customerMapper = customerMapper;
        this.clock = clock;
    }

    public CustomerDto registerCustomer(RegistrationRequest req) {
        validateRegistrationRequest(req);
        assertEmailNotTaken(normalizeEmail(req.getEmail()));
        Customer saved = persistCustomer(req);
        publishCustomerCreatedEvent(saved);
        sendWelcomeEmail(saved);
        return customerMapper.toDto(saved);
    }

    private void validateRegistrationRequest(RegistrationRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Request must not be null");
        }
        if (req.getFullName() == null || req.getFullName().isBlank()) {
            throw new ValidationException("Full name is required");
        }
        if (req.getFullName().trim().length() > 100) {
            throw new ValidationException("Full name must be at most 100 characters");
        }
        if (req.getEmail() == null || !req.getEmail().contains("@")) {
            throw new ValidationException("A valid email is required");
        }
        if (req.getPassword() == null || req.getPassword().length() < 12) {
            throw new ValidationException("Password must be at least 12 characters");
        }
    }

    // emails are stored and compared in lower case, without surrounding spaces
    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void assertEmailNotTaken(String email) {
        if (customerRepository.existsByEmail(email)) {
            log.warning("Duplicate registration attempt for " + email);
            throw new DuplicateEmailException("Email already registered: " + email);
        }
    }

    private Customer persistCustomer(RegistrationRequest req) {
        Customer customer = new Customer();
        customer.setFullName(req.getFullName().trim());
        customer.setEmail(normalizeEmail(req.getEmail()));
        customer.setPasswordHash(passwordHasher.hash(req.getPassword()));
        customer.setMarketingOptIn(req.isMarketingOptIn());
        customer.setStatus(CustomerStatus.PENDING_VERIFICATION);
        customer.setCreatedAt(Instant.now(clock));
        Customer saved = customerRepository.save(customer);
        log.info("Registered customer " + saved.getId());
        return saved;
    }

    private void publishCustomerCreatedEvent(Customer saved) {
        eventPublisher.publish(new CustomerCreatedEvent(
                saved.getId(), saved.getEmail(), saved.getCreatedAt()));
    }

    // a mail outage must not fail the registration
    private void sendWelcomeEmail(Customer saved) {
        String fullName = saved.getFullName();
        int space = fullName.indexOf(' ');
        String firstName = space > 0 ? fullName.substring(0, space) : fullName;
        try {
            mailer.send(saved.getEmail(),
                    "Welcome to the shop",
                    "Hi " + firstName + ", thanks for signing up. "
                            + "Please confirm your email address to activate your account.");
        } catch (MailException e) {
            log.warning("Welcome email failed for customer " + saved.getId() + ": " + e.getMessage());
        }
    }
}
