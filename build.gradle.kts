plugins {
    id("java")
    id("com.gradleup.shadow") version "9.6.1"
    id("idea")
    id("io.freefair.lombok") version "9.8.3"
}

repositories {
    mavenCentral()
    maven("https://jitpack.io")
}

val resolvedVersion: String by lazy {
    providers.gradleProperty("appVersion").orNull
        ?.removePrefix("v")
        ?: runCatching {
            val proc = ProcessBuilder("git", "describe", "--tags", "--always", "--dirty=-dirty")
                .directory(rootDir)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            if (proc.waitFor() == 0 && out.isNotEmpty()) out.removePrefix("v") else "0.0.0-dev"
        }.getOrDefault("0.0.0-dev")
}

val gitSha: String = providers.gradleProperty("gitSha").orElse("unknown").get()

group = "de.lunatig"
version = resolvedVersion

dependencies {
    implementation("com.github.twitch4j:twitch4j:1.27.0")
    implementation("net.dv8tion:JDA:6.8.0") {
        exclude(module = "opus-java")
    }
    implementation("ch.qos.logback:logback-classic:1.6.10")
    implementation("org.slf4j:slf4j-api:2.0.20")
    implementation("org.mariadb.jdbc:mariadb-java-client:4.0.0")
    implementation("io.github.cdimascio:dotenv-java:3.3.0")
    implementation("com.vaadin.external.google:android-json:0.0.20131108.vaadin1")
    implementation("com.github.Carleslc.Simple-YAML:Simple-Yaml:1.8.4")
    implementation("org.apache.httpcomponents.client5:httpclient5:5.7")
    implementation("com.sparkjava:spark-core:2.9.4")
    implementation("com.j256.ormlite:ormlite-core:6.1")
    implementation("com.j256.ormlite:ormlite-jdbc:6.1")
    implementation("com.github.ben-manes.caffeine:caffeine:3.3.1")

    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testImplementation("org.mockito:mockito-core:5.25.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")
}

val generatedLocalizationDir = layout.buildDirectory.dir("generated/sources/localization/java")
val generatedVersionDir = layout.buildDirectory.dir("generated/sources/version/java")

val localizationYamlPath: String =
    providers.gradleProperty("localizationYamlPath")
        .orElse(providers.environmentVariable("LOCALIZATION_YAML_PATH"))
        .orElse(rootProject.file("../k8s-deployments/apps/faibot/i18n/de_DE.yml").absolutePath)
        .get()

val targetPackage = "de.lunatig.faibot.localization.keys"

val generateLocalizationClasses = tasks.register<Exec>("generateLocalizationClasses") {
    group = "build setup"
    description = "Generates Java localization classes from external YAML"

    val outputPackageDir = generatedLocalizationDir.get().dir(targetPackage.replace('.', '/'))

    inputs.file(localizationYamlPath)
    outputs.dir(outputPackageDir)

    commandLine(
        "python",
        file("scripts/generate_localization_keys.py").absolutePath,
        localizationYamlPath,
        outputPackageDir.asFile.absolutePath,
        targetPackage
    )
}

val generateBuildInfo = tasks.register("generateBuildInfo") {
    group = "build setup"
    description = "Generates BuildInfo class with resolved version and git commit SHA"

    val outputDir = generatedVersionDir.get().asFile
    val versionStr = project.version.toString()
    inputs.property("version", versionStr)
    inputs.property("gitSha", gitSha)
    outputs.dir(outputDir)

    doLast {
        val pkgDir = outputDir.resolve("de/lunatig/faibot")
        pkgDir.mkdirs()
        pkgDir.resolve("BuildInfo.java").writeText(
            """
            package de.lunatig.faibot;

            public final class BuildInfo {
                public static final String VERSION = "$versionStr";
                public static final String GIT_SHA = "$gitSha";
                private BuildInfo() {}
            }
            """.trimIndent()
        )
    }
}

sourceSets {
    main {
        java {
            srcDir(generatedLocalizationDir)
            srcDir(generatedVersionDir)
        }
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    dependsOn(generateLocalizationClasses, generateBuildInfo)
}

tasks {
    shadowJar {
        archiveClassifier.set("")
        manifest {
            attributes(
                "Main-Class" to "de.lunatig.faibot.FaiBot",
                "Implementation-Title" to project.name,
                "Implementation-Version" to project.version.toString(),
                "Git-Commit" to gitSha
            )
        }
    }
}

tasks.test {
    useJUnitPlatform()
}