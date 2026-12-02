import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jmailen.gradle.kotlinter.tasks.FormatTask
import org.jmailen.gradle.kotlinter.tasks.LintTask
import java.security.MessageDigest
import java.util.HexFormat

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.intellij.platform.grammarkit")
    id("org.jetbrains.changelog")
    id("org.jmailen.kotlinter")
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        // 2025.2 (sinceBuild 252) bundles Kotlin stdlib 2.1, so the API and language level must stay at 2.1.
        apiVersion = KotlinVersion.KOTLIN_2_1
        languageVersion = KotlinVersion.KOTLIN_2_1
        allWarningsAsErrors = true
        // Without this, a class implementing a platform interface such as DynamicPluginListener gets stubs that
        // override and call every default method, which Plugin Verifier reports as deprecated and experimental use.
        jvmDefault = JvmDefaultMode.NO_COMPATIBILITY
    }
}

sourceSets {
    main {
        java.srcDir(tasks.generateLexer.map { it.targetRootOutputDir.get() })
        java.srcDir(tasks.generateParser.map { it.targetRootOutputDir.get() })
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity("2025.2.6.3")
        testFramework(TestFrameworkType.Platform)
    }

    // The platform test framework runs JUnit 3/4-style BasePlatformTestCase tests.
    testImplementation("junit:junit:4.13.2")
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "252"
            untilBuild = "263.*"
        }
    }

    pluginVerification {
        ides {
            select {
                types = listOf(IntelliJPlatformType.IntellijIdea)
                sinceBuild = "252"
                untilBuild = "263.*"
            }
            recommended()
        }
        // Every level except deprecated usages; checkDeprecatedUsages below allows exactly one of those.
        failureLevel = VerifyPluginTask.FailureLevel.ALL - VerifyPluginTask.FailureLevel.DEPRECATED_API_USAGES
    }
}

tasks.verifyPlugin {
    // The Plugin Verifier keeps extracted-plugins/ in a home dir that defaults to ~/.pluginVerifier, shared by every
    // checkout on the machine, so concurrent runs from two worktrees corrupt each other. Give each checkout its own.
    val verifierHome = layout.buildDirectory.dir("pluginVerifierHome").get().asFile
    systemProperty("plugin.verifier.home.dir", verifierHome.absolutePath)
}

// One deprecated API usage is allowed, and nothing else (DECISIONS.md, 2026-12-02). FileEditorManager.openFile(VirtualFile,
// boolean) is deprecated in 2026.3 and its replacement requestOpenFile is Experimental, which the standards forbid:
// https://github.com/JetBrains/intellij-community/blob/idea/263.8311.100/platform/analysis-api/src/com/intellij/openapi/fileEditor/FileEditorManager.kt
// Revisit when requestOpenFile is no longer Experimental. The verifier's ignore file cannot cover deprecated usages.
// Fails closed: with no verifier report at all the check fails.
val checkDeprecatedUsages = tasks.register("checkDeprecatedUsages") {
    group = "verification"
    description = "Fails if the Plugin Verifier reports a deprecated API usage other than the one allowed."
    val reports = layout.buildDirectory.dir("reports/pluginVerifier")
    doLast {
        val allowed = Regex(
            """Deprecated method com\.intellij\.openapi\.fileEditor\.FileEditorManager\.openFile\(""" +
                """com\.intellij\.openapi\.vfs\.VirtualFile \w+, boolean \w+\) .* is invoked in """ +
                """io\.github\.acalebratliff\.dotstudio\.DotUnloadListener\.pluginLoaded\(.*""",
        )
        val files = reports.get().asFile.walkTopDown().filter { it.isFile }.toList()
        if (files.none { it.name == "verification-verdict.txt" }) {
            throw GradleException("No Plugin Verifier report under ${reports.get().asFile}; run verifyPlugin first")
        }
        val unexpected = buildList {
            for (file in files.filter { it.name == "deprecated-usages.txt" }) {
                file.readLines().filter { it.isNotBlank() && !allowed.matches(it) }.forEach { add("${file.path}: $it") }
            }
        }
        if (unexpected.isNotEmpty()) {
            throw GradleException("Deprecated API usages other than the allowed one:\n" + unexpected.joinToString("\n"))
        }
    }
}

tasks.verifyPlugin {
    finalizedBy(checkDeprecatedUsages)
}

tasks.test {
    // Tests read their fixtures from src/test/testData by relative path, so Gradle must treat them as inputs.
    inputs.dir("src/test/testData").withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("testData")
}

// kotlinter only lints source sets, so the build scripts get tasks of their own, wired into lintKotlin and formatKotlin.
val buildScripts = layout.projectDirectory.asFileTree.matching { include("*.gradle.kts") }

val lintKotlinScripts = tasks.register<LintTask>("lintKotlinScripts") {
    group = "verification"
    description = "Runs lint on the Gradle Kotlin scripts."
    source(buildScripts)
    reports = mapOf("plain" to layout.buildDirectory.file("reports/ktlint/scripts.txt").get().asFile)
}

val formatKotlinScripts = tasks.register<FormatTask>("formatKotlinScripts") {
    group = "formatting"
    description = "Formats the Gradle Kotlin scripts."
    source(buildScripts)
}

tasks.configureEach { if (name == "lintKotlin") dependsOn(lintKotlinScripts) }
tasks.configureEach { if (name == "formatKotlin") dependsOn(formatKotlinScripts) }

tasks.generateLexer {
    sourceFile = layout.projectDirectory.file("src/main/grammars/Dot.flex")
}

tasks.generateParser {
    sourceFile = layout.projectDirectory.file("src/main/grammars/Dot.bnf")
    pathToParser = "io/github/acalebratliff/dotstudio/lang/parser/DotParser.java"
    pathToPsiRoot = "io/github/acalebratliff/dotstudio/lang/psi"
}

tasks.register<VerifyVendoredChecksums>("verifyVizJsChecksums") {
    group = "verification"
    description = "Checks the vendored viz-js files against the SHA-256s in third_party/viz-js/README.md."
    vendoredDir = layout.projectDirectory.dir("third_party/viz-js")
    report = layout.buildDirectory.file("vendored-checksums/viz-js.txt")
}

tasks.processResources {
    // A tampered renderer must never reach the plugin jar, so packaging waits for the checksum check.
    dependsOn("verifyVizJsChecksums")
    from(layout.projectDirectory.dir("third_party/viz-js/dist")) {
        into("preview/viz-js")
    }
}

tasks.test {
    // Tests must never start a real JCEF browser (CODING-STANDARDS 1.7); with JCEF off the preview shows its notice.
    systemProperty("ide.browser.jcef.enabled", "false")
}

tasks.check {
    dependsOn("verifyVizJsChecksums")
}

/**
 * Compares every file under [vendoredDir] (except its README.md) with the SHA-256 recorded for it in a README.md
 * table row of the form `` | `relative/path` | `sha256` | ... | ``.
 */
@CacheableTask
abstract class VerifyVendoredChecksums : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val vendoredDir: DirectoryProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun verify() {
        val root = vendoredDir.get().asFile
        val row = Regex("""^\|\s*`([^`]+)`\s*\|\s*`([0-9a-f]{64})`\s*\|""")
        val expected = root.resolve(README).readLines()
            .mapNotNull { row.find(it) }
            .associate { it.groupValues[1] to it.groupValues[2] }
        if (expected.isEmpty()) throw GradleException("No checksum rows found in ${root.resolve(README)}")

        val actual = root.walkTopDown()
            .filter { it.isFile && it.name != README }
            .associate { it.relativeTo(root).invariantSeparatorsPath to sha256(it) }

        val problems = buildList {
            (actual.keys - expected.keys).sorted().forEach { add("$it: not listed in $README") }
            (expected.keys - actual.keys).sorted().forEach { add("$it: listed in $README but missing") }
            expected.keys.intersect(actual.keys).sorted()
                .filter { expected[it] != actual[it] }
                .forEach { add("$it: expected ${expected[it]}, got ${actual[it]}") }
        }
        if (problems.isNotEmpty()) {
            throw GradleException("Vendored checksum mismatch in $root:\n" + problems.joinToString("\n"))
        }
        report.get().asFile.writeText(actual.toSortedMap().entries.joinToString("") { "${it.value}  ${it.key}\n" })
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return HexFormat.of().formatHex(digest.digest())
    }

    private companion object {
        const val README = "README.md"
    }
}
