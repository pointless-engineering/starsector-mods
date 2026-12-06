// The convention plugin applied by every mod (plugin id "starsector-mod").
plugins {
    `java-gradle-plugin`
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
    options.encoding = "UTF-8"
}

gradlePlugin {
    plugins {
        create("starsectorMod") {
            id = "starsector-mod"
            implementationClass = "engineering.pointless.starsector.gradle.StarsectorModPlugin"
        }
    }
}
