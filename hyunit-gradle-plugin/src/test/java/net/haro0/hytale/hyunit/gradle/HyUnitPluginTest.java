package net.haro0.hytale.hyunit.gradle;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the plugin's contract against a real Gradle build: it must register {@code hyunitTest}
 * with the arguments the server needs, wire it into {@code check}, and touch nothing else.
 */
class HyUnitPluginTest {

    @TempDir
    Path projectDir;

    @BeforeEach
    void writeProject() throws IOException {
        Files.writeString(projectDir.resolve("settings.gradle"), "rootProject.name = 'probe'\n");
        Files.writeString(projectDir.resolve("build.gradle"), """
            plugins {
                id 'net.haro0.hyunit'
            }

            tasks.register('reportFresh') {
                def fresh = tasks.named('hyunitFreshServerTest').get()
                def shared = tasks.named('hyunitTest').get()
                def freshPort = fresh.systemProperties['hyunit.port']
                def sharedPort = shared.systemProperties['hyunit.port']
                def freshForkEvery = fresh.forkEvery
                def freshDir = fresh.workingDir.name
                def sharedDir = shared.workingDir.name
                def finalizers = shared.finalizedBy.getDependencies(shared).collect { it.name }.sort()
                doLast {
                    println "FRESH_PORT=${freshPort}"
                    println "SHARED_PORT=${sharedPort}"
                    println "FRESH_FORK_EVERY=${freshForkEvery}"
                    println "FRESH_DIR=${freshDir}"
                    println "SHARED_DIR=${sharedDir}"
                    println "SHARED_FINALIZED_BY=${finalizers}"
                }
            }

            tasks.register('reportHyUnit') {
                def t = tasks.named('hyunitTest').get()
                def repoCount = repositories.size()
                def configNames = configurations.names.findAll { it.toLowerCase().contains('hyunittest') }.sort()
                def deps = configurations.findByName('hyunitTestImplementation')?.dependencies?.size() ?: 0
                def jvmArgs = t.jvmArgs
                def sysProps = t.systemProperties.keySet().sort()
                def forks = t.maxParallelForks
                def checkDeps = tasks.named('check').get().dependsOn.collect { it.toString() }
                doLast {
                    println "TASK_EXISTS=true"
                    println "JVM_ARGS=${jvmArgs}"
                    println "SYS_PROPS=${sysProps}"
                    println "FORKS=${forks}"
                    println "CHECK_DEPENDS=${checkDeps}"
                    println "REPO_COUNT=${repoCount}"
                    println "CONFIGS=${configNames}"
                    println "INJECTED_DEPS=${deps}"
                }
            }
            """);
        Files.createDirectories(projectDir.resolve("src/hyunitTest/java"));
    }

    private BuildResult run(String task) {
        return GradleRunner.create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments(task, "--stacktrace")
            .build();
    }

    @Test
    void registersHyunitTestWithTheArgumentsTheServerNeeds() {
        String out = run("reportHyUnit").getOutput();

        assertTrue(out.contains("TASK_EXISTS=true"), "hyunitTest task should be registered");
        // Gradle's JavaForkOptions hoists -Dkey=value out of jvmArgs into systemProperties, so
        // the -D settings are asserted as property keys and only -XX flags remain in jvmArgs.
        assertTrue(out.contains("java.util.logging.manager"),
            "the log manager property is mandatory; the server fails hard without it: " + out);
        // The agent is passed as -javaagent from doFirst, once the consumer's classpath is
        // resolvable, so it cannot be observed here. What this asserts instead is that the
        // self-attach flags are gone: they were only ever there to let the testkit attach to its
        // own JVM, which it no longer does.
        assertFalse(out.contains("jdk.attach.allowAttachSelf"),
            "self-attach is no longer used and its flag should not be set: " + out);
        assertFalse(out.contains("EnableDynamicAgentLoading"),
            "nothing loads an agent dynamically any more: " + out);
        assertTrue(out.contains("hyunit.assets"), "assets property missing: " + out);
        assertTrue(out.contains("hyunit.autoInstallAgent"), "agent-install marker missing: " + out);
        assertTrue(out.contains("hyunit.port"), "port property missing: " + out);
        assertTrue(out.contains("FORKS=1"), "the server is one-per-JVM, so forks must be 1: " + out);
    }

    @Test
    void wiresHyunitTestIntoCheck() {
        String out = run("reportHyUnit").getOutput();

        assertTrue(out.contains("CHECK_DEPENDS=") && out.contains("hyunitTest"),
            "check should depend on hyunitTest so build runs it: " + out);
    }

    @Test
    void givesFreshServerTestsTheirOwnJvmAndDirectory() {
        String out = run("reportFresh").getOutput();

        assertTrue(out.contains("FRESH_FORK_EVERY=1"),
            "a fresh server means a fresh JVM per class, which is what forkEvery buys: " + out);
        assertTrue(out.contains("FRESH_PORT=25599") && out.contains("SHARED_PORT=25599"),
            "the tasks never run together, so they share the consumer's configured port rather"
                + " than inventing a second one: " + out);
        assertFalse(out.contains("FRESH_DIR=hyunit-test-server"),
            "a fresh server must not load the shared run's saved universe: " + out);
        assertTrue(out.contains("SHARED_FINALIZED_BY=") && out.contains("hyunitFreshServerTest"),
            "running hyunitTest has to run the tagged tests too, or a @FreshServer test is"
                + " silently skipped by the command a consumer types: " + out);
    }

    @Test
    void createsItsOwnSourceSetAndLeavesTheConsumerBuildAlone() {
        String out = run("reportHyUnit").getOutput();

        assertTrue(out.contains("hyunitTestImplementation"),
            "a dedicated configuration should exist: " + out);
        assertTrue(out.contains("REPO_COUNT=0"),
            "the plugin must not inject repositories: " + out);
        assertTrue(out.contains("INJECTED_DEPS=0"),
            "the plugin must not inject dependencies: " + out);
    }
}
