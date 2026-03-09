# GraphQL Test Framework

A **reusable, enterprise-grade GraphQL testing framework** built with Java. Tests live inside the framework itself, following a TDD approach — write a failing test that describes expected API behaviour, then run it against any environment.

| Technology      | Version |
|-----------------|---------|
| Java            | 21      |
| Rest Assured    | 5.4.0   |
| TestNG          | 7.9.0   |
| Allure Reports  | 2.25.0  |
| AspectJ Weaver  | 1.9.21  |
| Jackson         | 2.16.1  |
| Maven           | 3.6+    |

---

## Table of Contents

1. [Introduction](#introduction)
2. [Architecture Overview](#architecture-overview)
3. [Installation Guide](#installation-guide)
4. [How to Write Tests](#how-to-write-tests)
5. [Allure Reports Guide](#allure-reports-guide)
6. [Configuration Guide](#configuration-guide)
7. [Parallel Execution](#parallel-execution)
8. [Extending the Framework](#extending-the-framework)
9. [API Reference](#api-reference)

---

## Introduction

### What is GraphQL?

GraphQL is a query language for APIs that allows clients to request exactly the data they need. Unlike REST, which exposes fixed endpoints, GraphQL uses a single endpoint where the client specifies the shape of the response via queries and mutations.

### Why is Testing GraphQL Different from REST?

| Aspect             | REST API               | GraphQL API                          |
|--------------------|------------------------|--------------------------------------|
| **Endpoint**       | Multiple URLs          | Single `/graphql` endpoint           |
| **Request**        | GET/POST/PUT/DELETE    | Always POST with query in body       |
| **Response**       | Fixed structure        | Dynamic, matches the query shape     |
| **Errors**         | HTTP status codes      | HTTP 200 with `errors` array         |
| **Validation**     | Status + body          | Must check `data` AND `errors` fields|
| **Over-fetching**  | Common problem         | Client controls response shape       |

This framework abstracts these GraphQL-specific concerns so test authors can focus on business logic rather than protocol details.

### TDD Approach

Tests in this framework follow Test-Driven Development:

1. **Write a failing test** that describes the expected API behaviour (`@Test` method)
2. **Define the query** in a `.graphql` file under `src/test/resources/graphql/queries/`
3. **Run against the target environment** — the framework handles the HTTP, reporting, and validation
4. Tests are co-located with the framework source; no separate consumer project is needed

---

## Architecture Overview

The framework uses a **layered architecture** with clear separation of concerns:

```
┌──────────────────────────────────────────────────────────────────┐
│                         YOUR TEST CODE                           │
│              (TestNG + Allure Reports, extends BaseApiTest)      │
├──────────────────────────────────────────────────────────────────┤
│                                                                  │
│   ┌──────────────┐   ┌──────────────┐   ┌──────────────────┐    │
│   │  Core Layer  │   │ Config Layer │   │  Utility Layer   │    │
│   │              │   │              │   │                  │    │
│   │ • Request    │   │ • Env Config │   │ • Query Reader   │    │
│   │ • Response   │   │ • Framework  │   │ • Data Loader    │    │
│   │ • Auth       │   │   Config     │   │ • Config Reader  │    │
│   └──────┬───────┘   └──────┬───────┘   └────────┬─────────┘    │
│          │                  │                     │             │
│   ┌──────▼──────────────────▼─────────────────────▼──────────┐  │
│   │                    Client Layer                          │  │
│   │  GraphQLClient → RestAssuredHttpClient → RetryHandler    │  │
│   └──────────────────────────┬───────────────────────────────┘  │
│                              │                                  │
│   ┌──────────────────────────▼────────────────────────────────┐  │
│   │              Validation Layer                             │  │
│   │  ResponseValidator • GraphQLAssertions • SchemaValidator  │  │
│   └───────────────────────────────────────────────────────────┘  │
│                                                                  │
│   ┌───────────────────────────────────────────────────────────┐  │
│   │              Reporting Layer (Allure)                     │  │
│   │  AllureTestNg listener • AllureRestAssured filter         │  │
│   │  Allure.step() calls throughout client + validators       │  │
│   └───────────────────────────────────────────────────────────┘  │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

### Data Flow

```
Test Method
    │
    ▼
GraphQLClient.executeQuery("getUser.graphql", variables)
    │
    ├─► QueryFileReader loads .graphql file from classpath (cached)
    ├─► GraphQLRequest.builder() builds JSON payload
    │
    ▼
RestAssuredHttpClient.post(requestJson)
    │
    ├─► Applies auth headers (AuthConfig)
    ├─► Applies timeout config (FrameworkConfig)
    ├─► AllureRestAssured filter captures request + response as attachments
    ├─► RetryHandler wraps execution with retries on failure
    │
    ▼
GraphQL Server (HTTP POST)
    │
    ▼
GraphQLResponse wraps raw Rest Assured Response
    │
    ├─► .getField("data.user.name")   → dot-path field extraction
    ├─► .hasErrors()                   → error detection
    ├─► .mapDataTo(UserDto.class)      → POJO mapping
    │
    ▼
ResponseValidator / GraphQLAssertions
    │
    ├─► .assertNoErrors()
    ├─► .assertFieldEquals(...)
    ├─► .assertResponseTimeLessThan(...)
    │
    ▼
Allure Results (target/allure-results/)
    → view with: allure serve target/allure-results
```

### Project Structure

```
graphql-test-framework/
│
├── src/main/java/com/graphql/framework/
│   ├── core/                  # Request, Response, AuthConfig, Operation enum
│   ├── client/                # GraphQLClient, RestAssuredHttpClient, RetryHandler
│   ├── config/                # EnvironmentConfig, FrameworkConfig
│   ├── validation/            # ResponseValidator, GraphQLAssertions, SchemaValidator, ErrorParser
│   ├── reporting/             # (reserved for future custom listeners)
│   └── utils/                 # QueryFileReader, TestDataLoader, ConfigReader
│
├── src/main/resources/
│   ├── config.properties      # Default configuration (env URLs, timeouts, auth)
│   └── logback.xml            # Logging config
│
├── src/test/java/com/graphql/framework/
│   ├── tests/
│   │   ├── BaseApiTest.java        # Base class — client setup, lifecycle hooks, Allure wiring
│   │   ├── countries/              # Runnable PoC tests (countries.trevorblades.com)
│   │   └── sampleTests/           # Sample stubs (require a custom server)
│   └── validation/
│       ├── CountryAssertions.java  # Domain-specific assertion helpers
│       └── ContinentAssertions.java
│
├── src/test/resources/
│   ├── testng.xml                  # Default suite (smoke group, parallel=methods, 5 threads)
│   ├── testng-smoke.xml            # Smoke suite (parallel=classes, 3 threads)
│   ├── testng-regression.xml       # Regression suite (parallel=classes, 3 threads)
│   ├── allure.properties           # Allure results directory config
│   ├── config.properties           # Test-specific config (overrides main config)
│   ├── graphql/
│   │   └── queries/                # .graphql query files used by tests
│   └── schemas/                    # JSON Schema files for schema validation
│
├── pom.xml
└── README.md
```

---

## Installation Guide

### Prerequisites

- **Java 21** installed
- **Maven 3.6+** installed
- **Allure CLI** installed (for viewing reports)
- **Git** installed

```bash
# Install Allure CLI (macOS)
brew install allure

# Install Allure CLI (other platforms)
# https://allurereport.org/docs/install/
```

### Step 1: Clone the Repository

```bash
git clone https://github.com/yourcompany/graphql-test-framework.git
cd graphql-test-framework
```

### Step 2: Configure the Target Environment

Edit `src/test/resources/config.properties` to point to your GraphQL server:

```properties
# Set the active environment
graphql.environment=qa

# Base URLs per environment — set the one you need
graphql.baseurl.dev=http://localhost:8080
graphql.baseurl.qa=https://qa-api.example.com
graphql.baseurl.stage=https://stage-api.example.com
graphql.baseurl.prod=https://api.example.com

graphql.endpoint.path=/graphql
```

You can also override without editing the file:

```bash
mvn test -Dgraphql.env=qa
mvn test -Dgraphql.env=stage
```

### Step 3: Add Your Query Files

Place `.graphql` files in `src/test/resources/graphql/queries/` (or `mutations/`):

```graphql
# src/test/resources/graphql/queries/getUser.graphql
query GetUser($id: ID!) {
  user(id: $id) {
    id
    name
    email
  }
}
```

### Step 4: Write Your Tests

Add test classes under `src/test/java/com/graphql/framework/tests/`. See [How to Write Tests](#how-to-write-tests) below.

### Step 5: Register Tests in the TestNG Suite

Add your test class to `src/test/resources/testng.xml`:

```xml
<suite name="GraphQL Test Suite" parallel="methods" thread-count="5" verbose="2">
    <listeners>
        <listener class-name="io.qameta.allure.testng.AllureTestNg"/>
    </listeners>
    <test name="User API Tests">
        <classes>
            <class name="com.graphql.framework.tests.user.UserQueryTest"/>
        </classes>
    </test>
</suite>
```

### Step 6: Run the Tests

```bash
# Run all tests
mvn clean test

# Run a specific test class
mvn test -Dtest=CountryQueryTest

# Run against a specific environment
mvn test -Dgraphql.env=stage

# Run smoke suite only
mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testng-smoke.xml

# Run full regression suite
mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testng-regression.xml
```

### Step 7: View the Allure Report

```bash
# Serve interactive report in browser (auto-opens)
allure serve target/allure-results

# Or generate static HTML
allure generate target/allure-results -o target/allure-report --clean
open target/allure-report/index.html
```

---

## How to Write Tests

All test classes extend `BaseApiTest`, which handles:
- Creating and wiring the `GraphQLClient` via `FrameworkConfig.fromDefaults()`
- Allure listener is registered globally in `testng.xml` — no `@Listeners` annotation needed on test classes
- `@BeforeMethod` / `@AfterMethod` lifecycle steps logged to Allure automatically

Test authors only write `@Test` methods.

### Step 1: Extend BaseApiTest

```java
import com.graphql.framework.tests.BaseApiTest;
import org.testng.annotations.Test;

public class UserQueryTest extends BaseApiTest {

    @Test(description = "Should fetch user by ID")
    public void shouldFetchUserById() {
        // client is inherited from BaseApiTest — do not redeclare it
        Map<String, Object> variables = Map.of("id", "123");
        GraphQLResponse response = client.executeQuery("getUser.graphql", variables);

        ResponseValidator.forResponse(response)
            .assertSuccess()
            .assertNoErrors()
            .assertFieldEquals("data.user.name", "John Doe")
            .assertResponseTimeLessThan(3000);
    }
}
```

> `client` is a `protected GraphQLClient` field on `BaseApiTest`, initialised once per test class from `config.properties`. Do not redeclare it as a field in your subclass — that shadows the parent field and creates a duplicate client.

### Step 2: Write a Query Test

```java
@Test(description = "Should fetch user by ID")
public void shouldFetchUserById() {
    Map<String, Object> variables = Map.of("id", "123");
    GraphQLResponse response = client.executeQuery("getUser.graphql", variables);

    ResponseValidator.forResponse(response)
        .assertSuccess()
        .assertNoErrors()
        .assertFieldEquals("data.user.name", "John Doe")
        .assertResponseTimeLessThan(3000);
}
```

### Step 3: Write a Mutation Test

```java
@Test(description = "Should create a new user")
public void shouldCreateUser() {
    Map<String, Object> variables = Map.of(
        "name", "Jane Doe",
        "email", "jane@example.com",
        "role", "ADMIN"
    );

    GraphQLResponse response = client.executeMutation("createUser.graphql", variables);

    GraphQLAssertions.assertThat(response)
        .hasData()
        .hasNoErrors()
        .fieldEquals("data.createUser.name", "Jane Doe")
        .fieldNotNull("data.createUser.id");
}
```

### Step 4: Use Inline Queries

```java
@Test(description = "Should list all users")
public void shouldListUsers() {
    GraphQLResponse response = client.execute("{ users { id name email } }");

    GraphQLAssertions.assertThat(response)
        .statusCode(200)
        .hasData()
        .hasNoErrors();
}
```

### Step 5: Handle Errors

```java
@Test(description = "Should return error for invalid field")
public void shouldHandleGraphQLErrors() {
    GraphQLResponse response = client.execute("{ invalidField }");

    Assert.assertTrue(response.hasErrors());

    GraphQLErrorParser parser = GraphQLErrorParser.from(response);
    String errorMessage = parser.getFirstErrorMessage();
    String errorCode = parser.getFirstErrorExtension("code");
}
```

### Step 6: Use the Request Builder (Advanced)

```java
@Test(description = "Should create user via request builder")
public void shouldUseRequestBuilder() {
    GraphQLRequest request = GraphQLRequest.builder()
        .query("mutation CreateUser($name: String!) { createUser(name: $name) { id } }")
        .variable("name", "Builder User")
        .operationName("CreateUser")
        .build();

    GraphQLResponse response = client.execute(request);
    Assert.assertNotNull(response.getField("data.createUser.id"));
}
```

### Step 7: Map Response to POJO

```java
public class UserData {
    public User user;
    public static class User {
        public String id;
        public String name;
        public String email;
    }
}

@Test(description = "Should map response to POJO")
public void shouldMapResponseToPojo() {
    GraphQLResponse response = client.executeQuery("getUser.graphql", Map.of("id", "1"));
    UserData data = response.mapDataTo(UserData.class);
    Assert.assertEquals(data.user.name, "John Doe");
}
```

### Step 8: Add Allure Metadata (Optional)

Enrich the Allure report with labels for filtering and organisation:

```java
import io.qameta.allure.*;

@Epic("User Management")
@Feature("User Queries")
@Test(description = "Should fetch user by ID", groups = {"smoke", "regression"})
@Story("Fetch user by ID")
@Severity(SeverityLevel.CRITICAL)
public void shouldFetchUserById() { ... }
```

### TestNG Annotations Quick Reference

| JUnit 5            | TestNG equivalent                    |
|--------------------|--------------------------------------|
| `@BeforeAll`       | `@BeforeClass` (non-static)          |
| `@BeforeEach`      | `@BeforeMethod`                      |
| `@AfterEach`       | `@AfterMethod`                       |
| `@AfterAll`        | `@AfterClass`                        |
| `@DisplayName("…")`| `@Test(description = "…")`           |
| `@ExtendWith(…)`   | listener in `testng.xml`             |
| `assertEquals(expected, actual)` | `Assert.assertEquals(actual, expected)` |

> **Note:** TestNG assertion parameter order is **reversed** from JUnit 5 — actual comes first, then expected.

---

## Allure Reports Guide

Allure is configured automatically via the `AllureTestNg` listener declared in `testng.xml`. No manual setup or flush calls are needed.

### How It Works

`AllureTestNg` hooks into the TestNG lifecycle and writes a JSON result file per test to `target/allure-results/` automatically:

| TestNG Event       | Allure Action                                       |
|--------------------|-----------------------------------------------------|
| `onTestStart`      | Creates a new test case entry                       |
| `onTestSuccess`    | Marks PASSED                                        |
| `onTestFailure`    | Marks FAILED + attaches exception + stack trace     |
| `onTestSkipped`    | Marks SKIPPED                                       |
| `Allure.step(…)`   | Adds a named step inside the test timeline          |

The `AllureRestAssured` filter (attached to every Rest Assured request) automatically adds the HTTP request and response as collapsible attachments on each test.

### What Gets Captured Automatically

| Attachment         | Content                                  |
|--------------------|------------------------------------------|
| Request Body       | Full GraphQL JSON payload                |
| Response Body      | Complete server response (pretty-printed)|
| Request Headers    | All HTTP headers sent                    |
| Response Status    | HTTP status code + time                  |
| Step trace         | Every `Allure.step()` call in order      |
| setUp / tearDown   | Per-method lifecycle markers             |
| Failure details    | Exception message + full stack trace     |

### Viewing the Report

```bash
# After mvn test — serve live interactive report
allure serve target/allure-results

# Generate static HTML (for CI artifacts)
allure generate target/allure-results -o target/allure-report --clean

# Open static report
open target/allure-report/index.html        # macOS
start target/allure-report/index.html       # Windows
xdg-open target/allure-report/index.html   # Linux
```

### Allure Annotations Reference

| Annotation              | Purpose                                    |
|-------------------------|--------------------------------------------|
| `@Epic("name")`         | Top-level grouping (e.g. "User Management")|
| `@Feature("name")`      | Mid-level grouping (e.g. "User Queries")   |
| `@Story("name")`        | Test scenario label                        |
| `@Severity(level)`      | `BLOCKER`, `CRITICAL`, `NORMAL`, `MINOR`   |
| `@Description("text")`  | Longer test description in the report      |
| `@Step("text")`         | Marks a method as a named Allure step      |
| `Allure.step("text")`   | Inline step from any method                |

---

## Configuration Guide

### Config File (`src/test/resources/config.properties`)

```properties
# Environment: dev, qa, stage, prod
graphql.environment=dev

# Base URLs per environment
graphql.baseurl.dev=http://localhost:8080
graphql.baseurl.qa=https://qa-api.example.com
graphql.baseurl.stage=https://stage-api.example.com
graphql.baseurl.prod=https://api.example.com

# Endpoint path (GraphQL uses a single endpoint)
graphql.endpoint.path=/graphql

# Timeouts (milliseconds)
graphql.timeout.connect=5000
graphql.timeout.read=30000

# Retry
graphql.retry.max=0
graphql.retry.delay=1000

# Logging (Rest Assured console output)
graphql.logging.enabled=false

# Auth (optional)
# graphql.auth.token=your-bearer-token-here

# Parallel execution
graphql.parallel.enabled=true
graphql.parallel.mode=methods
graphql.parallel.threads=5
```

### System Property Overrides

Override any config at runtime without editing files:

```bash
# Switch environment
mvn test -Dgraphql.env=qa

# Override base URL directly
mvn test -Dgraphql.baseurl=https://custom-server.com

# Set auth token
mvn test -Dgraphql.auth.token=my-secret-token

# Disable parallel execution
mvn test -Dparallel.enabled=false
```

### Priority Order

Configuration values are resolved in this order (highest wins):

1. **System properties** (`-D` flags passed to Maven)
2. **Config file** (`config.properties`)
3. **Builder defaults** (hardcoded in `FrameworkConfig.Builder`)

### Authentication

```java
// Bearer token only
AuthConfig auth = AuthConfig.bearerToken("jwt-token");

// Bearer token + custom headers
AuthConfig auth = AuthConfig.builder()
    .bearerToken("jwt-token")
    .header("X-API-Key", "api-key-value")
    .header("X-Tenant-ID", "tenant-123")
    .build();

// OAuth2 client credentials (fetches token automatically)
AuthConfig auth = AuthConfig.fromOAuth2(
    "https://auth.example.com/token",
    "client-id",
    "client-secret"
);
```

Auth can also be set via system property for CI pipelines:

```bash
mvn test -Dgraphql.auth.token=$CI_AUTH_TOKEN
```

---

## Parallel Execution

Parallel execution is controlled by the TestNG suite XML files and by `config.properties`.

### Suite Files

| File                    | `parallel` mode | `thread-count` | Run with                                                              |
|-------------------------|-----------------|----------------|-----------------------------------------------------------------------|
| `testng.xml`            | `methods`       | 5              | `mvn test` (default)                                                  |
| `testng-smoke.xml`      | `classes`       | 3              | `mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testng-smoke.xml` |
| `testng-regression.xml` | `classes`       | 3              | `mvn test -Dsurefire.suiteXmlFiles=src/test/resources/testng-regression.xml` |

### Parallel Mode Options

| Value       | Behaviour                                                      |
|-------------|----------------------------------------------------------------|
| `methods`   | Every `@Test` method runs in its own thread (most concurrent)  |
| `classes`   | Each test class runs in its own thread; methods within a class stay sequential |
| `tests`     | Each `<test>` block in the XML gets its own thread             |
| `none`      | Everything runs sequentially                                   |

### Enabling / Disabling via Config

```properties
# config.properties
graphql.parallel.enabled=true    # set to false to run sequentially
graphql.parallel.mode=methods
graphql.parallel.threads=5
```

### Enabling / Disabling via Command Line

```bash
# Run sequentially (useful for debugging a flaky test)
mvn test -Dgraphql.parallel.enabled=false

# Override thread count
mvn test -Dgraphql.parallel.threads=10
```

### Why Parallel is Safe Here

- `AllureTestNg` listener is thread-safe by design
- `AllureRestAssured` writes per-request attachments without shared state
- `GraphQLClient` and `RestAssuredHttpClient` hold no per-request mutable state
- `QueryFileReader` uses `ConcurrentHashMap` for its file cache
- `FrameworkConfig` is immutable after construction

---

## Extending the Framework

### Adding Custom Validators

```java
public class CustomValidator {

    public static void validateUserFormat(GraphQLResponse response) {
        ResponseValidator.forResponse(response)
            .assertHasData()
            .assertFieldNotNull("data.user.id")
            .assertFieldNotNull("data.user.email");

        String email = response.getField("data.user.email");
        Assert.assertTrue(email.contains("@"), "Email must contain @");
    }
}
```

### Adding Custom RestAssured Filters

```java
public class CustomLoggingFilter implements Filter {
    @Override
    public Response filter(FilterableRequestSpecification requestSpec,
                           FilterableResponseSpecification responseSpec,
                           FilterContext filterContext) {
        System.out.println("Request to: " + requestSpec.getURI());
        Response response = filterContext.next(requestSpec, responseSpec);
        System.out.println("Response: " + response.getStatusCode());
        return response;
    }
}
```

### Supporting New Auth Schemes

```java
AuthConfig auth = AuthConfig.builder()
    .header("Authorization", "Basic " + Base64.getEncoder()
        .encodeToString("user:pass".getBytes()))
    .header("X-API-Key", "key-value")
    .build();
```

### Loading Test Data from JSON Files

```java
// src/test/resources/testdata/userInput.json
// { "name": "John", "email": "john@test.com" }

Map<String, Object> variables = TestDataLoader.loadAsMap("testdata/userInput.json");
GraphQLResponse response = client.executeMutation("createUser.graphql", variables);
```

### Schema Validation

```java
ResponseValidator.forResponse(response)
    .assertSuccess()
    .assertNoErrors()
    .assertMatchesSchema("schemas/country-response.json");

// Or via GraphQLAssertions DSL
GraphQLAssertions.assertThat(response)
    .hasData()
    .hasNoErrors()
    .matchesSchema("schemas/country-response.json");
```

Schema files live in `src/test/resources/schemas/` and follow JSON Schema draft-07.

---

## API Reference

### `GraphQLClient`

| Method | Description |
|--------|-------------|
| `executeQuery(file, vars)` | Execute a query from a `.graphql` file with variables |
| `executeQuery(file)` | Execute a query with no variables |
| `executeMutation(file, vars)` | Execute a mutation from a `.graphql` file with variables |
| `executeMutation(file)` | Execute a mutation with no variables |
| `execute(query, vars)` | Execute an inline query/mutation string with variables |
| `execute(query)` | Execute an inline query string with no variables |
| `execute(GraphQLRequest)` | Execute a pre-built request object |

### `GraphQLResponse`

| Method | Description |
|--------|-------------|
| `getStatusCode()` | HTTP status code |
| `getBody()` | Full response body as string |
| `getData()` | The `data` JSON node |
| `getField(path)` | Extract value by dot-path (e.g., `data.user.name`), supports `items[0]` array notation |
| `extract(jsonPath)` | Rest Assured JsonPath extraction — returns typed value |
| `hasErrors()` | Whether GraphQL errors are present |
| `getErrors()` | List of `GraphQLError` objects |
| `getFirstErrorMessage()` | First error message string, or null |
| `mapDataTo(Class)` | Map `data` node to a POJO via Jackson |
| `mapTo(Class)` | Map entire response body to a POJO |
| `getResponseTimeMs()` | Response time in milliseconds |
| `getHeaders()` | Response headers as a map |

### `ResponseValidator` (fluent, logs Allure steps)

| Method | Description |
|--------|-------------|
| `assertStatusCode(code)` | Assert HTTP status code |
| `assertSuccess()` | Assert HTTP 200 |
| `assertNoErrors()` | Assert no GraphQL errors present |
| `assertHasErrors()` | Assert errors are present |
| `assertErrorMessageContains(text)` | Assert an error message contains the text |
| `assertFieldEquals(path, value)` | Assert field at dot-path equals expected value |
| `assertFieldNotNull(path)` | Assert field exists and is not null |
| `assertFieldNull(path)` | Assert field is absent / null |
| `assertFieldContains(path, text)` | Assert field value contains substring |
| `assertHasData()` | Assert `data` field is present |
| `assertDataKeyExists(key)` | Assert a specific key exists inside `data` |
| `assertMatchesSchema(resource)` | Validate response body against a JSON Schema file |
| `assertResponseTimeLessThan(ms)` | Assert response time under threshold in ms |

### `GraphQLAssertions` (alternative DSL)

```java
GraphQLAssertions.assertThat(response)
    .hasData()                       // data field present
    .hasNoErrors()                   // no GraphQL errors
    .hasErrors()                     // errors present
    .hasErrorCount(n)                // exactly n errors
    .fieldEquals(path, value)        // field equals value
    .fieldNotNull(path)              // field not null
    .fieldNull(path)                 // field is absent
    .fieldContains(path, string)     // field contains substring
    .statusCode(200)                 // HTTP status
    .responseTimeLessThan(ms)        // performance check
    .errorMessageContains(text)      // error message check
    .matchesSchema(resource);        // JSON Schema validation
```

### `GraphQLErrorParser`

| Method | Description |
|--------|-------------|
| `from(response)` | Create parser from a `GraphQLResponse` |
| `fromJson(json)` | Create parser from a raw JSON string |
| `hasErrors()` | Whether any errors are present |
| `getErrorCount()` | Number of errors |
| `getErrors()` | List of `ErrorDetail` objects |
| `getFirstErrorMessage()` | First error message string |
| `getFirstErrorExtension(key)` | Extension value from the first error |
| `getAllErrorMessages()` | All error message strings as a list |

### `AuthConfig`

| Method | Description |
|--------|-------------|
| `AuthConfig.bearerToken(token)` | Create config with a bearer token |
| `AuthConfig.fromOAuth2(url, id, secret)` | Fetch token via OAuth2 client credentials grant |
| `AuthConfig.fromOAuth2(url, id, secret, scope)` | Same with an explicit scope |
| `AuthConfig.builder()` | Fluent builder for token + custom headers |
| `getAllHeaders()` | Returns all headers including `Authorization: Bearer …` |

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request
