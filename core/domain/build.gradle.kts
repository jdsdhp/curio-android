plugins {
    alias(libs.plugins.curio.jvm.library)
    // Shared fakes for the layers that depend on the domain (consumed with testFixtures(...)).
    `java-test-fixtures`
}
