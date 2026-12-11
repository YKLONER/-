pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}

rootProject.name = "GlasmioDialer"

// 直接以源码方式引入 Glasmio，玻璃材质与动画全部来自本地上传的 0.1.6 源码
include(":glasmio-core", ":glasmio-glass", ":glasmio-ui", ":glasmio-scaffold", ":glasmio-preference", ":glasmio-icons")
listOf("core", "glass", "ui", "scaffold", "preference", "icons").forEach { m ->
    project(":glasmio-$m").projectDir = file("glasmio/glasmio-$m")
}

include(":app")
