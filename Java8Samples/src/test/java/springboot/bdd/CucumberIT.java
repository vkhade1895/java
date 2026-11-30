package springboot.bdd;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

/**
 * Runs all the BDD tests: every .feature file in src/test/resources/features, with the steps
 * in ApiSteps. Run this class to run them all.
 *
 * <p>Keywords: BDD, Cucumber, Gherkin, JUnit Platform Suite, @Suite, @IncludeEngines, feature
 * files with @SelectPackages, glue, HTML and JSON reports.
 *
 * <p>First written: 2026-11-30.
 */
// BDD (behaviour-driven development): the tests are written as examples in plain English
// (Given / When / Then) that a non-developer can read. Cucumber reads them and runs the Java
// method that matches each line (a "step definition").
//
// @Suite + @IncludeEngines("cucumber"): JUnit starts Cucumber.
// @SelectPackages("features"): run the .feature files in src/test/resources/features.
// GLUE: the package with the step definitions and the Spring setup.
// PLUGIN: "pretty" prints each step in the console. "html" and "json" save the report in
// target/cucumber-reports (target is Maven's build folder, so "mvn clean" deletes it):
// cucumber.html is for people, cucumber.json has the same results as data for CI tools.
// The name ends in IT, so it runs with the integration tests in "mvn verify".
@Suite
@IncludeEngines("cucumber")
@SelectPackages("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "springboot.bdd")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty,"
        + " html:target/cucumber-reports/cucumber.html,"
        + " json:target/cucumber-reports/cucumber.json")
public class CucumberIT {
}
