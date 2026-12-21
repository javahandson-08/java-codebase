// JDK 25+: module import declarations (JEP 511).
// Run: java ModuleImport.java
import module java.base;

void main() {
    var list = List.of(1, 2, 3);   // no explicit java.util import
    IO.println(list);
}
