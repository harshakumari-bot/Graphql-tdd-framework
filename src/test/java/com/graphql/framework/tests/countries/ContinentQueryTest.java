package com.graphql.framework.tests.countries;

import com.graphql.framework.core.GraphQLResponse;
import com.graphql.framework.tests.BaseApiTest;
import com.graphql.framework.validation.ContinentAssertions;
import com.graphql.framework.validation.ResponseValidator;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

/**
 * Proof-of-concept API tests for continent queries against the public Countries GraphQL API.
 * Endpoint: https://countries.trevorblades.com/graphql
 *
 * <p>Client initialization and lifecycle hooks (setUp, tearDown) are inherited
 * from {@link BaseApiTest}. Allure reporting is handled by the global listener
 * registered in {@code testng.xml}.</p>
 *
 * <p>Run with: {@code mvn test -Dtest=ContinentQueryTest}</p>
 */
public class ContinentQueryTest extends BaseApiTest {

    // =========================================================================
    // Single Continent Lookup
    // =========================================================================

    @Test(description = "Should fetch Europe and validate it has more than 30 countries", groups = {"smoke1", "regression"})
    public void shouldFetchEuropeWithCountries() {
        Map<String, Object> variables = Map.of("code", "EU");

        GraphQLResponse response = client.executeQuery("getContinent.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertHasData()
                .assertFieldEquals("data.continent.code", "EU")
                .assertFieldEquals("data.continent.name", "Europe");

        ContinentAssertions.assertContinentCountriesGreaterThan(response, 30);
    }

    @Test(description = "Should fetch Asia and confirm it contains India", groups = {"regression"})
    public void shouldFetchAsiaContainingIndia() {
        Map<String, Object> variables = Map.of("code", "AS");

        GraphQLResponse response = client.executeQuery("getContinent.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.continent.code", "AS")
                .assertFieldEquals("data.continent.name", "Asia");

        ContinentAssertions.assertContinentHasCountries(response);
        ContinentAssertions.assertContinentContainsCountryByName(response, "India");
    }

    @Test(description = "Should fetch North America and confirm it contains the United States", groups = {"regression"})
    public void shouldFetchNorthAmericaContainingUS() {
        Map<String, Object> variables = Map.of("code", "NA");

        GraphQLResponse response = client.executeQuery("getContinent.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.continent.name", "North America");

        ContinentAssertions.assertContinentHasCountries(response);
        ContinentAssertions.assertContinentContainsCountryByCode(response, "US");
    }

    @Test(description = "Should fetch Africa by code AF", groups = {"regression"})
    public void shouldFetchAfrica() {
        Map<String, Object> variables = Map.of("code", "AF");

        GraphQLResponse response = client.executeQuery("getContinent.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.continent.code", "AF")
                .assertFieldEquals("data.continent.name", "Africa");

        ContinentAssertions.assertContinentHasCountries(response);
    }

    // =========================================================================
    // All Continents
    // =========================================================================

    @Test(description = "Should fetch all 7 continents", groups = {"smoke", "regression"})
    public void shouldFetchAllSevenContinents() {
        GraphQLResponse response = client.executeQuery("getContinents.graphql");

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertHasData()
                .assertDataKeyExists("continents");

        ContinentAssertions.assertContinentsCount(response, 7);
    }

    @Test(description = "Should include all 7 continent codes", groups = {"regression"})
    public void shouldIncludeAllContinentCodes() {
        GraphQLResponse response = client.executeQuery("getContinents.graphql");

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors();

        ContinentAssertions.assertContinentCodesContainAll(response,
                List.of("AF", "AN", "AS", "EU", "NA", "OC", "SA"));
    }

    @Test(description = "Should include Oceania in the continents list", groups = {"regression"})
    public void shouldIncludeOceania() {
        GraphQLResponse response = client.executeQuery("getContinents.graphql");

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors();

        ContinentAssertions.assertContinentInList(response, "OC", "Oceania");
    }
}
