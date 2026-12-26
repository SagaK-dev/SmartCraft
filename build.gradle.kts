plugins {
    java
}

group = "com.sagakenichi"
version = "1.4.1"

repositories {
    mavenCentral()
    maven("https://hub.spigotmc.org/nexus/repository/snapshots/")
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:1.21.1-R0.1-SNAPSHOT")
    testImplementation("org.spigotmc:spigot-api:1.21.1-R0.1-SNAPSHOT")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}


val sourceCommitCheck by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.sagakenichi.smartcraft.SourceCommitCheck")
}

tasks.check {
    dependsOn(sourceCommitCheck)
}
