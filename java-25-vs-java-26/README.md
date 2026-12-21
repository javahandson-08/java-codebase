# Java 25 vs Java 26 examples

Runnable code for the article [Java 25 vs Java 26: Key Differences and Which to Use](https://javahandson.com/java-25-vs-java-26/) on javahandson.com.

Each file is a single-file program (a compact source file), so there is no build step: run it with `java File.java`.

Tested on Oracle JDK 25.0.4 and Oracle JDK 26.0.2.1 (build 26.0.2.1+1-7), Windows 11.

## What's inside

| File | JDK | What it shows |
|---|---|---|
| [`Hello.java`](Hello.java) | 25+ | Compact source file and instance `main` (JEP 512) |
| [`FlexibleConstructor.java`](FlexibleConstructor.java) | 25+ | Validation before `super()` (JEP 513) |
| [`ModuleImport.java`](ModuleImport.java) | 25+ | `import module java.base;` (JEP 511) |
| [`Http3Request.java`](Http3Request.java) | 26+ | HTTP/3 in the HTTP Client (JEP 517), set on the client vs on the request |
| [`FinalFieldMutation.java`](FinalFieldMutation.java) | 26 for the warning | Changing a `final` field with reflection (JEP 500) |

## Output

### Http3Request.java on JDK 26

```
> java Http3Request.java
HTTP_3 set on the client:
  status 200, protocol HTTP_2, alt-svc h3=":443"; ma=86400
  status 200, protocol HTTP_3, alt-svc h3=":443"; ma=86400
HTTP_3 set on the request:
  status 200, protocol HTTP_3, alt-svc h3=":443"; ma=86400
  status 200, protocol HTTP_3, alt-svc h3=":443"; ma=86400
```

Set on the client, the first request still used HTTP/2; HTTP/3 came after the server advertised it in `alt-svc`. Set on the request, HTTP/3 was used from the first call. A server without HTTP/3 (`java Http3Request.java https://openjdk.org/`) stays on HTTP/2 with no error. On JDK 25 the file does not compile: `HttpClient.Version.HTTP_3` does not exist there.

### FinalFieldMutation.java

JDK 25.0.4: the field changes silently.

```
Final field changed to: Bob
```

JDK 26.0.2.1, default:

```
WARNING: Final field name in class FinalFieldMutation$Person has been mutated reflectively by class FinalFieldMutation in unnamed module @3ec300f1 (file:/.../FinalFieldMutation.java)
WARNING: Use --enable-final-field-mutation=ALL-UNNAMED to avoid a warning
WARNING: Mutating final fields will be blocked in a future release unless final field mutation is enabled
Final field changed to: Bob
```

| JDK 26 option | Result |
|---|---|
| `--illegal-final-field-mutation=warn` (default) | Warning, field changed |
| `--illegal-final-field-mutation=allow` | No warning, field changed |
| `--illegal-final-field-mutation=deny` | `Blocked: ... is not allowed to mutate final fields` |
| `--enable-final-field-mutation=ALL-UNNAMED` | No warning, field changed |
