# Helloworld Annotation Library (`helloworld-annotation-lib`)

`helloworld-annotation-lib` is a Java 17 / Spring Boot library providing aspect-oriented structured action logging (`@ActionLogging`) and dynamic expression operators.

## Features

- **Action Logging Aspect (`@ActionLogging`)**: Intercept method invocations to generate structured action logs.
- **Custom Expression Operators**: Includes expression evaluation operators under `org.example.operator` (`Query`, `Concat`, `DateTime`, `ExcludeFields`, `Encryptor`, `Const`).
- **Auto-Configuration**: Automatic Spring integration via `META-INF/spring.factories`.
- **YAML Configuration & Codecs**: Dynamic configuration loading and context handling.

## Requirements

- **Java:** 17+
- **Build Tool:** Apache Maven 3.6+
- **Spring Boot:** 2.5.x / Spring 5.3.x

## Quick Start

### 1. Build and Install

```bash
mvn clean install
```

### 2. Add Dependency

Add the artifact dependency to your application's `pom.xml`:

```xml
<dependency>
    <groupId>org.example</groupId>
    <artifactId>helloworld-annotation-lib</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### 3. Usage Example

Annotate your Spring service or component methods with `@ActionLogging`:

```java
@Service
public class UserService {

    @ActionLogging(action = "USER_LOGIN", description = "User login attempt")
    public User login(String username, String password) {
        // Business logic
        return new User(username);
    }
}
```

## License

Apache License 2.0
