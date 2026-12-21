// JDK 25+: flexible constructor bodies (JEP 513). Validation runs before super().
// Run: java FlexibleConstructor.java
class Account {
    final long balance;

    Account(long balance) {
        if (balance < 0) {
            throw new IllegalArgumentException("Balance cannot be negative");
        }
        super();
        this.balance = balance;
    }
}

void main() {
    IO.println("Created account with balance " + new Account(500).balance);
    try {
        new Account(-1);
    } catch (IllegalArgumentException e) {
        IO.println("Rejected before super(): " + e.getMessage());
    }
}
