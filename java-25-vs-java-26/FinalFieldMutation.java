// JDK 26+: "Prepare to Make Final Mean Final" (JEP 500).
// Run: java FinalFieldMutation.java                                         -> warning, field changed
//      java --illegal-final-field-mutation=deny FinalFieldMutation.java     -> exception
import java.lang.reflect.Field;

class Person {
    private final String name;
    Person(String name) { this.name = name; }
    String name() { return name; }
}

void main() throws Exception {
    var person = new Person("Alice");
    Field f = Person.class.getDeclaredField("name");
    f.setAccessible(true);
    try {
        f.set(person, "Bob");
        IO.println("Final field changed to: " + person.name());
    } catch (IllegalAccessException e) {
        IO.println("Blocked: " + e.getMessage());
    }
}
