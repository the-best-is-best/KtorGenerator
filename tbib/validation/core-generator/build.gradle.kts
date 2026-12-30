plugins { id("org.github.tbib.coreApiGeneratorPlugin") }
tasks.generateCoreApiFiles {
    packageName.set("example")
    rootDir.set(layout.projectDirectory.dir("src/commonMain/kotlin"))
    useCaseScope.set("none")
    repositoryScope.set("none")
}
