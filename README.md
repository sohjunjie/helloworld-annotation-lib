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

## Sample Output

```log
2026-08-06 02:46:34.434  INFO [,,] 10780 --- [           main] org.example.Application                  : Started Application in 1.764 seconds (JVM running for 2.091)
2026-08-06 02:46:34.505  INFO [,,] 10780 --- [           main] org.example.logger.SpringActionLogger    : {"messageType":"BEFORE","invokeServiceFullMethodName":"org.example.classes.ClassA.execute","message":{},"logTime":1785955594453}
Executing GenClass B
2026-08-06 02:46:34.506  INFO [,,] 10780 --- [           main] org.example.logger.SpringActionLogger    : {"timeTaken":52,"messageType":"AFTER","invokeServiceFullMethodName":"org.example.classes.ClassA.execute","logTime":1785955594505}
2026-08-06 02:46:34.507  INFO [,,] 10780 --- [           main] org.example.logger.SpringActionLogger    : {"messageType":"BEFORE","invokeServiceFullMethodName":"org.example.classes.ClassB.execute","message":{},"logTime":1785955594507}
Executing GenClass B
2026-08-06 02:46:34.507  INFO [,,] 10780 --- [           main] org.example.logger.SpringActionLogger    : {"timeTaken":0,"messageType":"AFTER","invokeServiceFullMethodName":"org.example.classes.ClassB.execute","logTime":1785955594507}
```

