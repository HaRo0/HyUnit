package net.haro0.hytale.hyunit.gradle;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.FileCollection;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.testing.Test;

import java.io.File;

/**
 * Registers a {@code hyunitTest} task that boots a real Hytale server, along with a matching
 * {@code src/hyunitTest/java} source set.
 *
 * <p>Server-booting tests are kept off the standard {@code test} task deliberately: they need
 * JVM arguments an ordinary unit test should not carry, take seconds to start, and must not run
 * in parallel. {@code check} depends on {@code hyunitTest}, so {@code build} still runs them.
 *
 * <p>The plugin configures only the task and its source set. It adds no dependencies and no
 * repositories, so a consumer keeps full control of what they resolve and from where.
 */
public class HyUnitPlugin implements Plugin<Project> {

    private static final String TASK_NAME = "hyunitTest";
    private static final String LOG_MANAGER = "com.hypixel.hytale.logger.backend.HytaleLogManager";

    @Override
    public void apply(Project project) {
        project.getPluginManager().apply(JavaPlugin.class);

        HyUnitExtension extension = project.getExtensions().create("hyunit", HyUnitExtension.class);
        extension.getPatchline().convention("release");
        extension.getPort().convention(25599);
        extension.getAssets().convention(project.provider(() -> defaultAssetsPath(extension)));

        SourceSetContainer sourceSets = project.getExtensions()
            .getByType(JavaPluginExtension.class).getSourceSets();
        SourceSet main = sourceSets.getByName(SourceSet.MAIN_SOURCE_SET_NAME);
        SourceSet hyunitTest = sourceSets.create(TASK_NAME);

        // Inherit main's classpath the way the standard test source set does, so the Hytale
        // server types a mod compiles against are available to its server-booting tests too.
        FileCollection mainOutput = main.getOutput();
        hyunitTest.setCompileClasspath(mainOutput
            .plus(main.getCompileClasspath())
            .plus(project.getConfigurations().getByName(hyunitTest.getCompileClasspathConfigurationName())));
        hyunitTest.setRuntimeClasspath(hyunitTest.getOutput()
            .plus(mainOutput)
            .plus(main.getRuntimeClasspath())
            .plus(project.getConfigurations().getByName(hyunitTest.getRuntimeClasspathConfigurationName())));

        project.getTasks().register(TASK_NAME, Test.class, task -> {
            task.setGroup("verification");
            task.setDescription("Runs tests against a real in-process Hytale server.");
            task.setTestClassesDirs(hyunitTest.getOutput().getClassesDirs());
            task.setClasspath(hyunitTest.getRuntimeClasspath());
            task.useJUnitPlatform();

            // A universe under the project tree hits transient file locks during the server's
            // periodic saves, which crash the world thread and make runs flaky.
            File serverDir = new File(System.getProperty("java.io.tmpdir"), "hyunit-test-server");
            task.doFirst(t -> {
                project.delete(serverDir);
                serverDir.mkdirs();
            });
            task.setWorkingDir(serverDir);

            // The World transform only lands if the agent runs before any application class
            // loads, so the testkit jar goes on the command line. Resolved inside doFirst
            // because the consumer's classpath is not resolvable at configuration time, and
            // named rather than guessed so a renamed artifact fails loudly here.
            task.doFirst(t -> {
                File agent = hyunitTest.getRuntimeClasspath().getFiles().stream()
                    .filter(file -> file.getName().startsWith("hyunit-testkit-")
                        && file.getName().endsWith(".jar")
                        && !file.getName().contains("-junit5"))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No hyunit-testkit jar on the "
                        + TASK_NAME + " runtime classpath, so the agent cannot be installed and"
                        + " the World transform would never run. Add hyunit-testkit-junit5 to"
                        + " hyunitTestImplementation."));
                ((Test) t).jvmArgs("-javaagent:" + agent.getAbsolutePath());
            });

            task.jvmArgs("-Djava.util.logging.manager=" + LOG_MANAGER);
            task.systemProperty("hyunit.autoInstallAgent", "true");
            task.systemProperty("hyunit.assets", extension.getAssets().get());
            task.systemProperty("hyunit.port", extension.getPort().get().toString());

            task.setMaxParallelForks(1);
            task.getTestLogging().setShowStandardStreams(true);
        });

        project.getTasks().named("check").configure(check -> check.dependsOn(TASK_NAME));
        project.getTasks().withType(org.gradle.api.tasks.compile.JavaCompile.class)
            .configureEach(compile -> compile.getOptions().setDebug(true));
    }

    private static String defaultAssetsPath(HyUnitExtension extension) {
        String appData = System.getenv("APPDATA");
        String base = appData != null && !appData.isBlank()
            ? appData
            : System.getProperty("user.home") + File.separator + "AppData" + File.separator + "Roaming";
        return base + File.separator + "Hytale" + File.separator + "install" + File.separator
            + extension.getPatchline().get() + File.separator + "package" + File.separator + "game"
            + File.separator + "latest" + File.separator + "Assets.zip";
    }
}
