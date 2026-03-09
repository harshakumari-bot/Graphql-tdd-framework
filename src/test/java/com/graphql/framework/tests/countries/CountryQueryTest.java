package com.graphql.framework.tests.countries;

import com.graphql.framework.core.GraphQLRequest;
import com.graphql.framework.core.GraphQLResponse;
import com.graphql.framework.tests.BaseApiTest;
import com.graphql.framework.validation.CountryAssertions;
import com.graphql.framework.validation.ResponseValidator;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Proof-of-concept API tests against the public Countries GraphQL API.
 * Endpoint: https://countries.trevorblades.com/graphql
 *
 * <p>Client initialisation and lifecycle hooks (setUp, tearDown) are inherited
 * from {@link BaseApiTest}. Allure reporting is handled by the global listener
 * registered in {@code testng.xml}.</p>
 *
 * <p>Run with: {@code mvn test -Dtest=CountryQueryTest}</p>
 */
public class CountryQueryTest extends BaseApiTest {

    // =========================================================================
    // Single Country Lookups
    // =========================================================================

    @Test(description = "Should fetch United States by code US", groups = {"smoke", "regression"})
    public void shouldFetchUnitedStates() {
        Map<String, Object> variables = Map.of("code", "US");

        GraphQLResponse response = client.executeQuery("getCountry.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertHasData()
                .assertFieldEquals("data.country.code", "US")
                .assertFieldEquals("data.country.name", "United States")
                .assertFieldEquals("data.country.capital", "Washington D.C.")
                .assertFieldNotNull("data.country.emoji")
                .assertFieldNotNull("data.country.phone");
    }

    @Test(description = "Should fetch Germany and validate its continent", groups = {"regression"})
    public void shouldFetchGermanyWithContinent() {
        Map<String, Object> variables = Map.of("code", "DE");

        GraphQLResponse response = client.executeQuery("getCountry.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.country.code", "DE")
                .assertFieldEquals("data.country.name", "Germany")
                .assertFieldEquals("data.country.capital", "Berlin")
                .assertFieldEquals("data.country.currency", "EUR")
                .assertFieldEquals("data.country.continent.code", "EU")
                .assertFieldEquals("data.country.continent.name", "Europe");
    }

    @Test(description = "Should fetch Japan with currency JPY and capital Tokyo", groups = {"regression"})
    public void shouldFetchJapanCurrencyAndCapital() {
        Map<String, Object> variables = Map.of("code", "JP");

        GraphQLResponse response = client.executeQuery("getCountry.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.country.name", "Japan")
                .assertFieldEquals("data.country.capital", "Tokyo")
                .assertFieldEquals("data.country.currency", "JPY")
                .assertFieldNotNull("data.country.emoji");
    }

    @Test(description = "Should fetch India with correct continent and currency", groups = {"regression"})
    public void shouldFetchIndiaWithContinentAndCurrency() {
        Map<String, Object> variables = Map.of("code", "IN");

        GraphQLResponse response = client.executeQuery("getCountry.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.country.name", "India")
                .assertFieldEquals("data.country.capital", "New Delhi")
                .assertFieldEquals("data.country.currency", "INR")
                .assertFieldEquals("data.country.continent.code", "AS")
                .assertFieldEquals("data.country.continent.name", "Asia");
    }

    // =========================================================================
    // All Countries
    // =========================================================================

    @Test(description = "Should fetch all countries — list size exceeds 200", groups = {"smoke", "regression"})
    public void shouldFetchAllCountries() {
        GraphQLResponse response = client.executeQuery("getCountries.graphql");

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertHasData()
                .assertDataKeyExists("countries");

        CountryAssertions.assertCountriesListSizeGreaterThan(response, 200);
    }

    // =========================================================================
    // Languages — nested array access
    // =========================================================================

    @Test(description = "Should fetch Canada with at least 2 official languages", groups = {"regression"})
    public void shouldFetchCanadaWithBilingualLanguages() {
        Map<String, Object> variables = Map.of("code", "CA");

        GraphQLResponse response = client.executeQuery("getCountry.graphql", variables);

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.country.name", "Canada");

        CountryAssertions.assertCountryHasLanguages(response, "English", "French");
    }

    // =========================================================================
    // Inline Query
    // =========================================================================

    @Test(description = "Should execute an inline query for Brazil", groups = {"regression"})
    public void shouldExecuteInlineQueryForBrazil() {
        GraphQLResponse response = client.execute(
                "query { country(code: \"BR\") { name capital currency } }");

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.country.name", "Brazil")
                .assertFieldEquals("data.country.capital", "Brasília");
    }

    // =========================================================================
    // GraphQLRequest Builder
    // =========================================================================

    @Test(description = "Should fetch France using the GraphQLRequest builder", groups = {"smoke", "regression"})
    public void shouldFetchFranceUsingRequestBuilder() {
        ResponseValidator.forResponse(client.execute(GraphQLRequest.builder()
                        .query("query GetCountry($code: ID!) { country(code: $code) { name capital currency continent { name } } }")
                        .variable("code", "FR")
                        .operationName("GetCountry")
                        .build()))
                .assertSuccess()
                .assertNoErrors()
                .assertFieldEquals("data.country.name", "France")
                .assertFieldEquals("data.country.capital", "Paris")
                .assertFieldEquals("data.country.currency", "EUR")
                .assertFieldEquals("data.country.continent.name", "Europe");
    }

    // =========================================================================
    // Performance
    // =========================================================================

    @Test(description = "Should respond within 5 seconds", groups = {"regression"})
    public void shouldRespondWithinFiveSeconds() {
        GraphQLResponse response = client.executeQuery("getCountry.graphql", Map.of("code", "AU"));

        ResponseValidator.forResponse(response)
                .assertSuccess()
                .assertResponseTimeLessThan(5000);
    }
}
