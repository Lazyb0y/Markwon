import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.ScopedArtifacts
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.Sync
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import org.jetbrains.kotlin.abi.tools.AbiFilters
import org.jetbrains.kotlin.abi.tools.AbiTools
import javax.inject.Inject

/**
 * Keeps each library's public API in `api/<module>.api`, so a change to it can't go unnoticed:
 * - `apiCheck` (part of `check`) fails when the compiled public API differs from that file;
 * - `apiDump` writes the file again, after an intended change.
 *
 * The dump lists the public and protected declarations of the release build's classes, Java and
 * Kotlin alike, as a JVM caller sees them. It's made by the ABI tools of the Kotlin Gradle plugin
 * (`org.jetbrains.kotlin:abi-tools`), run in a worker with their own classpath.
 */
internal fun Project.configureApiCheck(abiToolsNotation: Any) {
    val abiTools = configurations.create("markwonAbiTools") {
        isCanBeConsumed = false
        isCanBeResolved = true
        description = "The ABI tools that make the public API dump"
    }
    dependencies.add(abiTools.name, abiToolsNotation)

    val apiBuild = tasks.register<ApiBuildTask>("apiBuild") {
        description = "Writes the public API of the release build's classes to build/api"
        classpath.from(abiTools)
        dump.set(layout.buildDirectory.file("api/${project.name}.api"))
    }

    extensions.getByType<LibraryAndroidComponentsExtension>().onVariants(
        extensions.getByType<LibraryAndroidComponentsExtension>().selector().withBuildType("release")
    ) { variant ->
        variant.artifacts
            .forScope(ScopedArtifacts.Scope.PROJECT)
            .use(apiBuild)
            .toGet(ScopedArtifact.CLASSES, ApiBuildTask::jars, ApiBuildTask::directories)
    }

    val apiFile = layout.projectDirectory.file("api/${project.name}.api")

    val apiCheck = tasks.register<ApiCheckTask>("apiCheck") {
        group = "verification"
        description = "Checks that the public API matches api/${project.name}.api"
        classpath.from(abiTools)
        expected.set(apiFile)
        actual.set(apiBuild.flatMap { it.dump })
        projectPath.set(project.path)
    }

    tasks.register<Sync>("apiDump") {
        group = "other"
        description = "Writes the public API to api/${project.name}.api, after an intended change"
        from(apiBuild.flatMap { it.dump })
        into(layout.projectDirectory.dir("api"))
    }

    tasks.named("check") {
        dependsOn(apiCheck)
    }
}

@CacheableTask
abstract class ApiBuildTask : DefaultTask() {

    @get:Classpath
    abstract val jars: ListProperty<RegularFile>

    @get:Classpath
    abstract val directories: ListProperty<Directory>

    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    @get:OutputFile
    abstract val dump: RegularFileProperty

    @get:Inject
    abstract val workerExecutor: WorkerExecutor

    @TaskAction
    fun build() {
        workerExecutor.classLoaderIsolation { classpath.from(this@ApiBuildTask.classpath) }
            .submit(ApiBuildWork::class.java) {
                inputs.from(jars, directories)
                dump.set(this@ApiBuildTask.dump)
            }
    }
}

abstract class ApiCheckTask : DefaultTask() {

    @get:Classpath
    abstract val classpath: ConfigurableFileCollection

    // optional at configuration, so a missing file fails with a message instead of a validation error
    @get:Internal
    abstract val expected: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val actual: RegularFileProperty

    @get:Internal
    abstract val projectPath: Property<String>

    @get:Inject
    abstract val workerExecutor: WorkerExecutor

    @TaskAction
    fun check() {
        val expectedFile = expected.get().asFile
        if (!expectedFile.exists()) {
            throw GradleException(
                "${projectPath.get()} has no public API file, ${expectedFile.name}. " +
                    "Run `./gradlew ${projectPath.get()}:apiDump` and commit the file."
            )
        }
        workerExecutor.classLoaderIsolation { classpath.from(this@ApiCheckTask.classpath) }
            .submit(ApiCheckWork::class.java) {
                expected.set(expectedFile)
                actual.set(this@ApiCheckTask.actual)
                projectPath.set(this@ApiCheckTask.projectPath)
            }
    }
}

interface ApiBuildParameters : WorkParameters {
    val inputs: ConfigurableFileCollection
    val dump: RegularFileProperty
}

abstract class ApiBuildWork : WorkAction<ApiBuildParameters> {
    override fun execute() {
        val classFiles = parameters.inputs.asFileTree.matching { include("**/*.class", "**/*.jar") }.files
        val filters = AbiFilters(
            includedClasses = emptySet(),
            // the library's generated classes, which apps get from their own build
            excludedClasses = setOf("**.R", "**.R.*", "**.BuildConfig"),
            includedAnnotatedWith = emptySet(),
            excludedAnnotatedWith = emptySet(),
        )
        val text = StringBuilder()
        AbiTools.getInstance(javaClass.classLoader).printJvmDump(text, classFiles.sortedBy { it.path }, filters)
        parameters.dump.get().asFile.writeText(text.toString())
    }
}

interface ApiCheckParameters : WorkParameters {
    val expected: RegularFileProperty
    val actual: RegularFileProperty
    val projectPath: Property<String>
}

abstract class ApiCheckWork : WorkAction<ApiCheckParameters> {
    override fun execute() {
        val expected = parameters.expected.get().asFile
        val actual = parameters.actual.get().asFile
        val diff = AbiTools.getInstance(javaClass.classLoader).filesDiff(expected, actual) ?: return
        val path = parameters.projectPath.get()
        throw GradleException(
            "The public API of $path differs from ${expected.name}:\n\n$diff\n\n" +
                "If the change is intended, run `./gradlew $path:apiDump` and commit the file."
        )
    }
}
