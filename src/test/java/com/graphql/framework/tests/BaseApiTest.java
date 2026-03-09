package com.graphql.framework.tests;

import com.graphql.framework.client.GraphQLClient;
import com.graphql.framework.config.FrameworkConfig;
import io.qameta.allure.Allure;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

import java.lang.reflect.Method;

/**
 * Base class for all GraphQL API test suites.
 *
 * <p>Centralises the test lifecycle hooks and Allure reporting wiring so that
 * every subclass automatically gets:</p>
 * <ul>
 *   <li>Allure listener registered globally via {@code testng.xml}</li>
 *   <li>{@code @BeforeMethod} — logs test name as an Allure step before each test</li>
 *   <li>{@code @AfterMethod}  — logs completion as an Allure step after each test</li>
 *   <li>{@code @BeforeClass}  — creates a new {@link GraphQLClient} for each class</li>
 * </ul>
 *
 * <h3>TestNG lifecycle order per test method</h3>
 * <ol>
 *   <li>{@code AllureTestNg.onTestStart} — creates the Allure test node (via testng.xml listener)</li>
 *   <li>{@link #setUp} ({@code @BeforeMethod}) — logs setUp step to Allure</li>
 *   <li>The {@code @Test} method executes</li>
 *   <li>{@link #tearDown} ({@code @AfterMethod}) — logs tearDown step to Allure</li>
 *   <li>{@code AllureTestNg.onTestSuccess} / {@code onTestFailure} — marks result</li>
 * </ol>
 */
public abstract class BaseApiTest {

    // =========================================================================
    // Suite teardown — inherited and executed once per subclass
    // =========================================================================

    protected GraphQLClient client;

    protected FrameworkConfig buildConfig() {
        return FrameworkConfig.fromDefaults();
    }

    @BeforeClass(alwaysRun = true)
    public void suiteSetUp() {
        client = new GraphQLClient(buildConfig());
    }
    
    /**
     * No-op teardown retained for subclass override compatibility.
     * Allure writes per-test JSON results automatically — no manual flush required.
     */
    @AfterClass(alwaysRun = true)
    public void baseSuiteTearDown() {
    }

    // =========================================================================
    // Per-test lifecycle — inherited by every subclass
    // =========================================================================

    /**
     * Runs before each test method. Logs the method name as an Allure step.
     *
     * @param method TestNG-injected test method metadata
     */
    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {
        Allure.step("setUp — " + method.getName());
    }

    /**
     * Runs after each test method. Logs the method name as an Allure step.
     * The AllureTestNg listener then marks the test as PASS or FAIL.
     *
     * @param method TestNG-injected test method metadata
     */
    @AfterMethod(alwaysRun = true)
    public void tearDown(Method method) {
        Allure.step("tearDown — " + method.getName());
    }
}
