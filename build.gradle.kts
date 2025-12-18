import org.gradle.plugins.ide.idea.model.IdeaLanguageLevel
import org.jetbrains.gradle.ext.runConfigurations
import org.jetbrains.gradle.ext.settings

plugins {
    id("org.jetbrains.gradle.plugin.idea-ext") version "1.3"
    id("com.gtnewhorizons.retrofuturagradle") version "2.0.2"
}

val id = "randomthings"
val plugin = "lumien.randomthings.asm.LoadingPlugin"

val jvmCommonArgs = "-Dfile.encoding=UTF-8 -XX:+UseStringDeduplication"

group= "lumien.randomthings"
version = "1.0.4"

minecraft {
    mcVersion = "1.12.2"
    username = "Desoroxxx"
    extraRunJvmArguments = listOf("-Dforge.logging.console.level=debug", "-Dfml.coreMods.load=${plugin}") + jvmCommonArgs.split(" ")
}

repositories {
    maven {
        url = uri("https://maven.cil.li/")
    }
    maven{
        url = uri("https://dvs1.progwml6.com/files/maven")
    }
}

dependencies {
    compileOnly("li.cil.oc:OpenComputers:MC1.12.1-1.7.0.7+:api")
    compileOnly(rfg.deobf("mezz.jei:jei_1.12.2:4.10.0.199"))
}

// Set the toolchain version to decouple the Java we run Gradle with from the Java used to compile and run the mod
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
        vendor.set(JvmVendorSpec.ADOPTIUM)
    }
}

tasks {
    arrayOf(deobfuscateMergedJarToSrg, srgifyBinpatchedJar).forEach {
        it.configure {
            accessTransformerFiles.from(project.files("src/main/resources/META-INF/${id}_at.cfg"))
        }
    }

    processResources {
        val expandProperties = mapOf(
                "version" to project.version,
                "id" to id
        )

        inputs.properties(expandProperties)

        filesMatching("**/*.*") {
            val inclusions = arrayOf("mcmod.info")
            if (inclusions.any { path.endsWith(it) })
                expand(expandProperties)
        }
    }


    withType<Jar>  {
        manifest {
            attributes(
                    "ModSide" to "CLIENT",
                    "FMLAT" to "${id}_at.cfg",
                    "FMLCorePlugin" to plugin,
                    "FMLCorePluginContainsFMLMod" to "true",
                    "ForceLoadAsMod" to "true"
            )
        }
    }

    withType<JavaCompile>{
        options.encoding = "UTF-8"

        options.isFork = true
        options.forkOptions.jvmArgs = jvmCommonArgs.split(" ") + "-Xmx2G"
    }
}

idea {
    module {
        inheritOutputDirs = true
        excludeDirs.addAll(setOf(".github", ".gradle", ".idea", "build", "gradle", "run", "gradlew", "gradlew.bat", "desktop.ini").map(::file))
    }

    project {
        settings {
            jdkName = "1.8"
            languageLevel = IdeaLanguageLevel("JDK_1_8")

            runConfigurations {
                listOf("Client", "Server", "Obfuscated Client", "Obfuscated Server", "Vanilla Client", "Vanilla Server").forEach { name ->
                    create(name, org.jetbrains.gradle.ext.Gradle::class.java) {
                        val prefix = name.substringBefore(" ").let { if (it == "Obfuscated") "Obf" else it }
                        val suffix = name.substringAfter(" ").takeIf { it != prefix } ?: ""
                        taskNames = setOf("run$prefix$suffix")

                        jvmArgs = jvmCommonArgs
                    }
                }
            }
        }
    }
}
