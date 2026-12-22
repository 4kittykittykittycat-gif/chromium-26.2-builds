plugins {
	id("java")
}

dependencies {
	// order matters: platform-lwjgl's Platform* bodies shadow :platform's stubs
	implementation(project(":platform-lwjgl"))
	implementation(project(":platform"))
	implementation(project(":game"))
}

tasks.register<JavaExec>("eaglercraftDebugRuntime") {
	group = "eaglercraft"
	description = "Run the 26.2 desktop client (debug)"
	// platform-lwjgl first: its Platform* bodies must shadow the :platform stubs
	classpath = project(":platform-lwjgl").extensions.getByType<SourceSetContainer>()["main"].output +
		sourceSets["main"].runtimeClasspath
	mainClass = "net.lax1dude.eaglercraft.v1_8.internal.lwjgl.MainClass"
	workingDir = rootProject.layout.projectDirectory.dir("run").asFile
	javaLauncher = javaToolchains.launcherFor {
		languageVersion = JavaLanguageVersion.of(25)
	}
	jvmArgs(
		"-Xmx4G", "-Xms1G", "-Deagler.hosted=true",
		"-Djava.library.path=" + layout.projectDirectory.dir("natives").asFile.absolutePath,
		"--enable-native-access=ALL-UNNAMED"
	)
	args(
		"hide-renderdoc",
		"--version", "26.2-eagler",
		"--gameDir", ".",
		"--assetsDir", rootProject.layout.projectDirectory.dir("assets").asFile.absolutePath,
		"--assetIndex", "32",
		"--username", "Matej",
		"--accessToken", "0",
		"--userType", "legacy"
	)
	doFirst {
		workingDir.mkdirs()
	}
}

tasks.register<JavaExec>("buildAssetsEPK") {
	group = "eaglercraft"
	description = "Pack the 26.2 asset tree into assets.epk (the eaglercraft packager)"
	dependsOn(":game:processResources")
	// JavaExec already tracks its classpath and arguments. Declare the actual
	// resource tree and archive so unchanged packaging keeps the verified bytes.
	inputs.dir(project(":game").layout.projectDirectory.dir("src/main/resources"))
		.withPathSensitivity(PathSensitivity.RELATIVE)
	outputs.file(layout.buildDirectory.file("epk/assets.epk"))
	classpath = sourceSets["main"].runtimeClasspath
	mainClass = "net.lax1dude.eaglercraft.v1_8.sp.server.export.EPKPackagerMain"
	args(
		project(":game").layout.projectDirectory.dir("src/main/resources").asFile.absolutePath,
		layout.buildDirectory.file("epk/assets.epk").get().asFile.absolutePath,
		"assets.epk"
	)
}

// Audit-only baseline for measuring the exact archive cost of entries excluded
// by buildAssetsEPK. It is deliberately not a dependency of any regular build.
tasks.register<JavaExec>("buildAssetsEPKWithWebUnreachable") {
	group = "verification"
	description = "Pack an audit baseline including web-unreachable assets"
	dependsOn(":game:processResources")
	inputs.dir(project(":game").layout.projectDirectory.dir("src/main/resources"))
		.withPathSensitivity(PathSensitivity.RELATIVE)
	outputs.file(layout.buildDirectory.file("epk/assets-with-web-unreachable.epk"))
	classpath = sourceSets["main"].runtimeClasspath
	mainClass = "net.lax1dude.eaglercraft.v1_8.sp.server.export.EPKPackagerMain"
	args(
		project(":game").layout.projectDirectory.dir("src/main/resources").asFile.absolutePath,
		layout.buildDirectory.file("epk/assets-with-web-unreachable.epk").get().asFile.absolutePath,
		"assets.epk",
		"--include-web-unreachable"
	)
}

// Lunar port CI: silent stand-ins for sounds.epk / music.epk when the kit's real
// audio archives are not available (game runs without sound). Not used otherwise.
for (name in listOf("sounds", "music")) {
	tasks.register<JavaExec>("buildPlaceholder${name.replaceFirstChar { it.uppercase() }}EPK") {
		outputs.file(layout.buildDirectory.file("placeholder-audio/$name.epk"))
		classpath = sourceSets["main"].runtimeClasspath
		mainClass = "net.lunar.tools.PlaceholderEPKMain"
		args(layout.buildDirectory.file("placeholder-audio/$name.epk").get().asFile.absolutePath, "$name.epk")
	}
}
tasks.register("buildPlaceholderAudio") {
	dependsOn("buildPlaceholderSoundsEPK", "buildPlaceholderMusicEPK")
}

// Pack any directory into an EPK (used by wasm-toolchain/fetch-game-audio.sh for
// sounds.epk / music.epk). Usage: -PepkInput=<dir> -PepkOutput=<file> -PepkName=<name>
tasks.register<JavaExec>("packEPK") {
	group = "eaglercraft"
	description = "Pack a directory into an EPK archive"
	classpath = sourceSets["main"].runtimeClasspath
	mainClass = "net.lax1dude.eaglercraft.v1_8.sp.server.export.EPKPackagerMain"
	argumentProviders.add(CommandLineArgumentProvider {
		listOf(
			project.property("epkInput").toString(),
			project.property("epkOutput").toString(),
			project.property("epkName").toString(),
			"--include-web-unreachable"
		)
	})
}
