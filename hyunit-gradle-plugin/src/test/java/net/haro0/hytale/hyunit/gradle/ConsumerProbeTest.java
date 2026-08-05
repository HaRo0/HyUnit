package net.haro0.hytale.hyunit.gradle;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Builds a throwaway consumer project that resolves HyUnit entirely from a build-local repository, and
 * runs its {@code hyunitTest} task for real.
 *
 * <p>This is the only thing that exercises the published artifacts as a consumer receives them: the
 * plugin marker, the POMs, and transitive resolution. Every other test in the repo either configures
 * its task by hand or resolves modules by project substitution, both of which bypass all three. It is
 * also the only thing that proves plugin-configured settings actually boot a server — the sibling
 * tests here inspect the task's configuration and stop short of running it.
 *
 * <p>It is deliberately not part of {@code test}: it boots a Hytale server, so it is slow and binds a
 * port. It runs from the {@code consumerProbe} task instead, on the same terms as the full suite —
 * once, at the end, with no other server running.
 *
 * <p>The port is not the default. HyUnit's own suite binds 25599, and this would collide with a run
 * that has one open.
 */
class ConsumerProbeTest {

    private static final String VERSION = System.getProperty("hyunit.probeVersion", "0.1.0");

    /**
     * The build-local repository the probe resolves from. Not mavenLocal: a test must not write
     * into a shared location outside the project as a side effect of running, and a repository the
     * build owns cannot be stale because the task republishes into it first.
     */
    private static final String REPO = System.getProperty("hyunit.probeRepo");

    /**
     * The same path with forward slashes. A Windows path lands inside a Groovy string literal in
     * the generated build files, where a backslash is an escape and the settings file will not
     * compile.
     */
    private static final String REPO_URI = REPO == null ? null : REPO.replace('\\', '/');
    private static final int PORT = 25601;

    @TempDir
    Path projectDir;

    @Test
    void aConsumerResolvesHyUnitFromTheProbeRepositoryAndBootsAServer() throws IOException {
        requirePublished();
        writeProject();

        BuildResult result = GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withArguments("hyunitTest", "--stacktrace")
            .forwardOutput()
            .build();

        assertEquals(TaskOutcome.SUCCESS, result.task(":hyunitTest").getOutcome(),
            "the consumer's hyunitTest task should run and pass");
        assertTrue(result.getOutput().contains("BUILD SUCCESSFUL"), result.getOutput());
    }

    /**
     * Fails with the command to run rather than with a resolution error twenty lines deep. The
     * probe reads what was last published, so a plugin change that has not been published is a
     * stale run rather than a failing one — which is worth saying out loud.
     */
    private static void requirePublished() {
        assertNotNull(REPO, "hyunit.probeRepo must name the build-local repository the task"
            + " publishes into. Without it the probe would resolve from wherever it could, which is"
            + " how it used to read artifacts nobody had refreshed.");
        Path repo = Path.of(REPO);
        Path marker = repo.resolve("net/haro0/hyunit/net.haro0.hyunit.gradle.plugin");
        Path testkit = repo.resolve("net/haro0/hytale/hyunit-testkit-junit5/" + VERSION);
        assertTrue(Files.isDirectory(marker) && Files.isDirectory(testkit),
            "HyUnit " + VERSION + " is not in " + repo + ", so a consumer cannot resolve it. The"
                + " consumerProbe task publishes both builds there before running, so this means"
                + " that step did not happen.");
    }

    private void writeProject() throws IOException {
        Files.writeString(projectDir.resolve("settings.gradle"), """
            pluginManagement {
                repositories {
                    maven { url = uri("%s") }
                    gradlePluginPortal()
                    mavenCentral()
                    maven { url 'https://maven.hytale-modding.info/releases' }
                }
            }
            rootProject.name = 'consumer-probe'
            """.formatted(REPO_URI));

        // Exactly the declarations a modder adds on top of an ordinary hytale-mod project: the
        // plugin, a repository, and one dependency. Anything more here would be the probe helping
        // the consumer setup along, which is the thing it exists to check.
        Files.writeString(projectDir.resolve("build.gradle"), """
            plugins {
                id 'org.jetbrains.gradle.plugin.idea-ext' version '1.3'
                id 'hytale-mod' version '0.8.1'
                id 'net.haro0.hyunit' version '%s'
            }

            group = 'probe'
            version = '1.0.0'

            repositories {
                maven { url = uri("%s") }
                mavenCentral()
                maven { url 'https://maven.hytale-modding.info/releases' }
            }

            dependencies {
                hyunitTestImplementation 'net.haro0.hytale:hyunit-testkit-junit5:%s'
                hyunitTestImplementation 'org.junit.jupiter:junit-jupiter:5.11.3'
            }

            hyunit { port = %d }
            """.formatted(VERSION, REPO_URI, VERSION, PORT));

        Path main = projectDir.resolve("src/main/java/probe");
        Files.createDirectories(main);
        Files.writeString(main.resolve("Probe.java"),
            "package probe;\npublic final class Probe { private Probe() {} }\n");

        Path test = projectDir.resolve("src/hyunitTest/java/probe");
        Files.createDirectories(test);
        Files.writeString(test.resolve("ConsumerProbeTest.java"), """
            package probe;

            import net.haro0.hytale.hyunit.test.HytaleServerTest;
            import net.haro0.hytale.hyunit.testkit.TestServer;
            import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
            import org.junit.jupiter.api.Test;

            import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnServer;

            /**
             * One test on purpose. This proves the consumer path, not the API — the testkit's own
             * suite covers the API far better, and every test added here is one more thing to keep
             * working for no coverage that does not already exist.
             *
             * <p>It touches the assertion layer rather than plain JUnit because that is published
             * surface reached through a static import, so a consumer who cannot resolve it fails
             * here rather than in their own project.
             */
            class ConsumerProbeTest extends HytaleServerTest {

                @Test
                void aBotJoinsAndTheServerAgrees(TestServer server) throws Exception {
                    try (TestPlayer bot = server.join("ProbeBot")) {
                        assertOnServer(bot).joined();
                    }
                }
            }
            """);
    }
}
