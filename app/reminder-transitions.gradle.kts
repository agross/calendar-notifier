import java.net.URI
import java.security.MessageDigest

// Keep TLC outside the Android and test classpaths. Reuse a verified release across clean builds.
val tlc = providers.environmentVariable("TLA2TOOLS_JAR").map { File(it) }
    .getOrElse(gradle.gradleUserHomeDir.resolve("caches/tlaplus/1.8.0/tla2tools.jar"))
val fetchTlc = tasks.register("fetchReminderTlc") {
    val jar = tlc
    val supplied = providers.environmentVariable("TLA2TOOLS_JAR").isPresent
    val offline = gradle.startParameter.isOffline
    if (supplied) inputs.file(jar) else outputs.file(jar)
    doLast {
        val bytes = if (jar.exists()) jar.readBytes() else {
            check(!offline && !supplied) { "Missing TLC jar at $jar" }
            val url = URI("https://github.com/tlaplus/tlaplus/releases/download/v1.8.0/tla2tools.jar")
            url.toURL().openStream().use { it.readBytes() }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        check(digest.joinToString("") { "%02x".format(it) } ==
            "b6cd3c359d6b9f5ee8af6699fb8e0e87606cbbff644954fbe79fd8f4b68da6f7") {
            "Unexpected TLC jar at $jar. Supply the TLA+ 1.8.0 release via TLA2TOOLS_JAR."
        }
        if (!jar.exists()) {
            jar.parentFile.mkdirs()
            jar.writeBytes(bytes)
        }
    }
}

val modelDir = rootProject.file("docs/tla")
// Run the uninstrumented lifecycle and both fairness configurations independently of replay.
val checkReminderModels = tasks.register("checkReminderModels")
listOf("ReminderLifecycle", "ReminderProgress", "TimelyDelivery").forEach { config ->
    val model = if (config == "TimelyDelivery") "ReminderProgress" else config
    val verify = tasks.register<JavaExec>("check$config") {
        dependsOn(fetchTlc)
        classpath = files(tlc)
        mainClass.set("tlc2.TLC")
        workingDir(modelDir)
        args("-metadir", temporaryDir.absolutePath, "-noGenerateSpecTE", "-config", "$config.cfg", model)
    }
    checkReminderModels.configure { dependsOn(verify) }
}

// Independent bounded models keep the cross-product of unrelated choices out of TLC.
listOf("ReminderTransitions", "Occurrences", "CalendarChanges", "Wakeups", "Persistence", "ConcurrentActions", "ClockChanges").forEach { model ->
    val base = model == "ReminderTransitions"
    val name = if (base) "transitions" else model
    val trace = layout.buildDirectory.file("generated/tla/$name.txt").get().asFile
    val export = tasks.register<JavaExec>("export${model.removeSuffix("Transitions")}Transitions") {
        if (base) inputs.file(modelDir.resolve("ReminderLifecycle.tla"))
        if (model == "Occurrences") inputs.file(modelDir.resolve("OccurrenceCore.tla"))
        dependsOn(fetchTlc)
        classpath = files(tlc)
        mainClass.set("tlc2.TLC")
        workingDir(modelDir)
        inputs.files(modelDir.resolve("$model.tla"), modelDir.resolve("$model.cfg"))
        outputs.file(trace)
        args("-metadir", temporaryDir.absolutePath, "-noGenerateSpecTE", model)
        doFirst { standardOutput = trace.outputStream().buffered() }
        doLast { standardOutput.close() }
    }
    tasks.withType<Test>().configureEach {
        dependsOn(export)
        inputs.file(trace)
        systemProperty("reminder.$name", trace.absolutePath)
    }
}
