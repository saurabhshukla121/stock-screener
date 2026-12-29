plugins {
  base
  id("org.springframework.boot") version "3.5.16" apply false
  id("io.spring.dependency-management") version "1.1.7" apply false
}

allprojects {
  group = "com.stockscreener"
  version = "0.1.0-SNAPSHOT"
}

subprojects {
  apply(plugin = "java")

  extensions.configure<JavaPluginExtension> {
    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
  }

  tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    testLogging { events("failed", "skipped") }
  }
}
