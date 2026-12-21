// JDK 25+: compact source file (JEP 512). No class, no static, no String[] args.
// Run: java Hello.java
void main() {
    IO.println("Hello from Java " + Runtime.version().feature() + "!");
}
