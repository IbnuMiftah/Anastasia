import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        allRules = false
    }

    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            allWarningsAsErrors.set(true)
        }
    }

    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
}

tasks.register("verifyArchitecture") {
    group = "verification"
    description = "Enforces module boundaries, ViewModel hygiene, and bans comment slop or anti-patterns."

    doLast {
        val violations = mutableListOf<String>()
        val sourceRoots = listOf(
            "core/model",
            "core/reader",
            "core/ai",
            "core/storage",
            "core/ui",
            "feature/library",
            "feature/reader",
            "feature/lookup-history",
            "app",
        )

        val forbiddenMainPatterns = listOf(
            Regex("""\bGlobalScope\b""") to
                "Do not use GlobalScope; inject a structured CoroutineScope.",
            Regex("""Thread\.sleep\s*\(""") to
                "Do not call Thread.sleep; use suspend delay or a CoroutineDispatcher.",
            Regex("""\brunBlocking\s*[({]""") to
                "Do not use runBlocking in production code; propagate suspend instead.",
            Regex("""\bprintln\s*\(""") to
                "Do not use println in production code; return typed results or use structured logging.",
            Regex("""//\s*(workaround|quick\s*fix|hack|temp)\b""", RegexOption.IGNORE_CASE) to
                "Do not leave workaround/hack comments; fix the root cause or encode a typed invariant.",
        )

        val forbiddenViewModelImports = listOf(
            Regex("""^import\s+android\.content\.Context\b""", RegexOption.MULTILINE) to
                "ViewModels must not import android.content.Context; inject a repository or use case.",
            Regex("""^import\s+android\.app\.Activity\b""", RegexOption.MULTILINE) to
                "ViewModels must not import android.app.Activity; expose UI state/events instead.",
            Regex("""^import\s+android\.view\.View\b""", RegexOption.MULTILINE) to
                "ViewModels must not import android.view.View; keep ViewModels UI-toolkit agnostic.",
        )

        sourceRoots.forEach { modulePath ->
            val mainDir = rootProject.file("$modulePath/src/main")
            if (mainDir.exists()) {
                mainDir.walkTopDown()
                    .filter { it.isFile && it.extension == "kt" }
                    .forEach { file ->
                        val content = file.readText()
                        val rel = file.relativeTo(rootProject.projectDir).path

                        forbiddenMainPatterns.forEach { (regex, message) ->
                            if (regex.containsMatchIn(content)) {
                                violations += "$rel: $message"
                            }
                        }

                        if (modulePath.startsWith("core/") &&
                            modulePath != "core/storage" &&
                            modulePath != "core/ui"
                        ) {
                            if (Regex("""^import\s+android(x)?\.""", RegexOption.MULTILINE).containsMatchIn(content)) {
                                violations += "$rel: Pure Kotlin module '$modulePath' must not import android.* or androidx.*."
                            }
                        }

                        if (modulePath == "core/model") {
                            if (Regex("""^import\s+java\.(io|net)\.""", RegexOption.MULTILINE).containsMatchIn(content)) {
                                violations += "$rel: ':core:model' must remain pure domain types without java.io or java.net."
                            }
                        }

                        if (file.name.endsWith("ViewModel.kt")) {
                            forbiddenViewModelImports.forEach { (regex, message) ->
                                if (regex.containsMatchIn(content)) {
                                    violations += "$rel: $message"
                                }
                            }
                        }

                        if (modulePath.startsWith("feature/")) {
                            val ownPackageSegment = modulePath.removePrefix("feature/").replace("-", "")
                            val featureImportRegex = Regex("""^import\s+com\.anastasia\.feature\.([a-z0-9_]+)\.""", RegexOption.MULTILINE)
                            featureImportRegex.findAll(content).forEach { match ->
                                val importedFeature = match.groupValues[1]
                                if (importedFeature != ownPackageSegment) {
                                    violations += "$rel: Feature '$modulePath' must not import from feature '$importedFeature'. Move shared contracts to ':core:*'."
                                }
                            }
                            if (Regex("""Color\s*\(\s*0x[0-9A-Fa-f]+""").containsMatchIn(content)) {
                                violations += "$rel: Feature '$modulePath' must not hardcode Color(0x...) hex literals; use AnastasiaTheme.colors from ':core:ui'."
                            }
                        }
                    }
            }

            val buildFile = rootProject.file("$modulePath/build.gradle.kts")
            if (buildFile.exists() && modulePath.startsWith("feature/")) {
                val buildText = buildFile.readText()
                if (Regex("""project\(":feature:""").containsMatchIn(buildText)) {
                    violations += "$modulePath/build.gradle.kts: Feature modules must not depend on other :feature:* modules. Move shared contracts to :core:*."
                }
            }
        }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Architecture / determinism violations found:\n" +
                    violations.joinToString("\n") { " - $it" },
            )
        }
        logger.lifecycle("verifyArchitecture: PASSED (0 violations)")
    }
}
