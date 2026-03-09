package com.graphql.framework.validation;

import com.graphql.framework.core.GraphQLResponse;
import io.qameta.allure.Allure;
import org.testng.Assert;

import java.util.List;
import java.util.Map;

/**
 * Domain-specific assertion helpers for country responses.
 *
 * <p>Extracts the multi-step list validation blocks that would otherwise
 * clutter test methods, keeping test bodies focused on intent.</p>
 */
public final class CountryAssertions {

    private CountryAssertions() {}

    /**
     * Asserts that the {@code data.countries} list exceeds {@code minSize} entries.
     *
     * @return the actual list size (for optional use in log messages)
     */
    public static int assertCountriesListSizeGreaterThan(GraphQLResponse response, int minSize) {
        List<Object> countries = response.extract("data.countries");
        Assert.assertNotNull(countries, "Countries list should not be null");
        Assert.assertTrue(countries.size() > minSize,
                "Expected more than " + minSize + " countries but got " + countries.size());
        Allure.step("Total countries returned: <b>" + countries.size() + "</b>");
        return countries.size();
    }

    /**
     * Asserts that {@code data.country.languages} contains each of the {@code expectedNames}.
     *
     * @return the full list of language name strings (for optional use in log messages)
     */
    public static List<String> assertCountryHasLanguages(GraphQLResponse response, String... expectedNames) {
        List<Map<String, String>> languages = response.extract("data.country.languages");
        Assert.assertNotNull(languages, "Languages should not be null");
        Assert.assertTrue(languages.size() >= expectedNames.length,
                "Expected at least " + expectedNames.length + " languages but got: " + languages);

        List<String> languageNames = languages.stream().map(l -> l.get("name")).toList();
        for (String expected : expectedNames) {
            Assert.assertTrue(languageNames.contains(expected),
                    "Expected language '" + expected + "' not found in: " + languageNames);
        }

        Allure.step("Country languages: <b>" + languageNames + "</b>");
        return languageNames;
    }
}
