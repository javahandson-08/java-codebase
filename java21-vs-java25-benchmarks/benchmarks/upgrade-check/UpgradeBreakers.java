import java.lang.reflect.Field;

/**
 * Things that behave differently once you move from Java 21 to Java 25.
 * Run the same file on both JDKs and compare the output (stdout AND stderr).
 *
 *   java UpgradeBreakers.java
 *
 * 1. sun.misc.Unsafe memory access: deprecated for removal in JDK 23 (JEP 471). From JDK 24 the JVM
 *    prints a warning the first time it is used (JEP 498). Many older libraries still do this.
 * 2. Security Manager: permanently disabled in JDK 24 (JEP 486). System.setSecurityManager always throws.
 *    On Java 21 it can still be enabled with -Djava.security.manager=allow (run-all.ps1 tries both).
 */
@SuppressWarnings({"removal", "deprecation"})
public class UpgradeBreakers {

    public static void main(String[] args) {
        System.out.println("Java " + Runtime.version()
                + " | java.security.manager=" + System.getProperty("java.security.manager"));
        unsafeMemoryAccess();
        securityManager();
    }

    static void unsafeMemoryAccess() {
        try {
            Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            sun.misc.Unsafe unsafe = (sun.misc.Unsafe) f.get(null);
            long address = unsafe.allocateMemory(16);
            unsafe.putLong(address, 42L);
            long value = unsafe.getLong(address);
            unsafe.freeMemory(address);
            System.out.println("[Unsafe] allocateMemory/putLong/getLong worked, value=" + value
                    + "  (on JDK 24+ look for a WARNING on stderr)");
        } catch (Throwable t) {
            System.out.println("[Unsafe] failed: " + t);
        }
    }

    static void securityManager() {
        try {
            System.setSecurityManager(new SecurityManager() {
                @Override
                public void checkPermission(java.security.Permission perm) {
                    // allow everything; we only want to see whether installing one is possible
                }
            });
            System.out.println("[SecurityManager] installed successfully");
        } catch (Throwable t) {
            System.out.println("[SecurityManager] " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }
}
