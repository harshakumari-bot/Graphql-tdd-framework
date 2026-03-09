package com.graphql.framework.validation;

import com.graphql.framework.core.GraphQLResponse;
import io.qameta.allure.Allure;
import org.testng.Assert;

import java.util.List;
import java.util.Map;

/**
 * Domain-specific assertion helpers for continent responses.
 *
 * <p>Extracts multi-step list validation blocks from {@code ContinentQueryTest},
 * keeping each test method focused on a single verifiable intent.</p>
 */
public final class ContinentAssertions {

    private ContinentAssertions() {}

    /**
     * Asserts that {@code data.continent.countries} contains more than {@code minSize} entries.
     *
     * @return the actual country count (for optional use in log messages)
     */
    public static int assertContinentCountriesGreaterThan(GraphQLResponse response, int minSize) {
        List<Object> countries = response.extract("data.continent.countries");
        Assert.assertNotNull(countries, "Continent should have countries");
        Assert.assertTrue(countries.size() > minSize,
                "Expected more than " + minSize + " countries but got: " + countries.size());
        Allure.step("Continent country count: <b>" + countries.size() + "</b>");
        return countries.size();
    }

    /**
     * Asserts that {@code data.continent.countries} is non-null and non-empty.
     */
    public static void assertContinentHasCountries(GraphQLResponse response) {
        List<Map<String, String>> countries = response.extract("data.continent.countries");
        Assert.assertNotNull(countries, "Continent should have countries");
        Assert.assertFalse(countries.isEmpty(), "Continent should have at least one country");
    }

    /**
     * Asserts that {@code data.continent.countries} contains a country with the given {@code name}.
     */
    public static void assertContinentContainsCountryByName(GraphQLResponse response, String name) {
        List<Map<String, String>> countries = response.extract("data.continent.countries");
        boolean found = countries.stream().anyMatch(c -> name.equals(c.get("name")));
        Assert.assertTrue(found, "Continent should contain country with name '" + name + "'");
    }

    /**
     * Asserts that {@code data.continent.countries} contains a country with the given {@code code}.
     */
    public static void assertContinentContainsCountryByCode(GraphQLResponse response, String code) {
        List<Map<String, String>> countries = response.extract("data.continent.countries");
        boolean found = countries.stream().anyMatch(c -> code.equals(c.get("code")));
        Assert.assertTrue(found, "Continent should contain country with code '" + code + "'");
    }

    /**
     * Asserts that {@code data.continents} has exactly {@code expectedSize} entries.
     *
     * @return the actual count (for optional use in log messages)
     */
    public static int assertContinentsCount(GraphQLResponse response, int expectedSize) {
        List<Object> continents = response.extract("data.continents");
        Assert.assertNotNull(continents, "Continents list should not be null");
        Assert.assertEquals(continents.size(), expectedSize,
                "Expected exactly " + expectedSize + " continents but got " + continents.size());
        Allure.step("Total continents returned: <b>" + continents.size() + "</b>");
        return continents.size();
    }

    /**
     * Asserts that {@code data.continents} contains every code in {@code expectedCodes}.
     *
     * @return the extracted code list (for optional use in log messages)
     */
    public static List<String> assertContinentCodesContainAll(GraphQLResponse response, List<String> expectedCodes) {
        List<Map<String, String>> continents = response.extract("data.continents");
        Assert.assertNotNull(continents, "Continents list should not be null");

        List<String> codes = continents.stream().map(c -> c.get("code")).toList();
        for (String expected : expectedCodes) {
            Assert.assertTrue(codes.contains(expected),
                    "Expected continent code '" + expected + "' not found in: " + codes);
        }

        Allure.step("Continent codes found: <b>" + codes + "</b>");
        return codes;
    }

    /**
     * Asserts that a continent entry matching both {@code code} and {@code name} exists
     * in {@code data.continents}.
     */
    public static void assertContinentInList(GraphQLResponse response, String code, String name) {
        List<Map<String, String>> continents = response.extract("data.continents");
        Assert.assertNotNull(continents, "Continents list should not be null");
        boolean found = continents.stream()
                .anyMatch(c -> code.equals(c.get("code")) && name.equals(c.get("name")));
        Assert.assertTrue(found,
                "Continent with code '" + code + "' and name '" + name + "' should be in the list");
    }
}
