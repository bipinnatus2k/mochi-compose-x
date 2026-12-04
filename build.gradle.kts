// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.maven.publish) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.binary.compatibility.validator)
}

// 格式检查：ktlint + Compose 规则，所有源码文件带 Apache-2.0 许可头（和 miuix 一致）
spotless {
    val ktlintVersion = libs.versions.ktlint.get()
    val composeRules = "io.nlopez.compose.rules:ktlint:${libs.versions.composeRules.get()}"
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**", "spotless/**", "artifacts/**")
        ktlint(ktlintVersion).customRuleSets(listOf(composeRules))
        licenseHeaderFile(rootProject.file("spotless/copyright.kt"))
    }
    kotlinGradle {
        target("**/*.kts")
        targetExclude("**/build/**", "spotless/**", "artifacts/**")
        ktlint(ktlintVersion)
        // 许可头后面正文的第一行
        licenseHeaderFile(rootProject.file("spotless/copyright.kts"), "^(plugins|import|pluginManagement|rootProject|@file)")
    }
}

// 基线配置文件（baseline-prof.txt）：系统按它预先编译库和演示代码，刚装好时第一次出现的转场、模糊不必解释执行。
// 打包工具不展开按包的通配，只认逐个类的规则，所以按编译产物生成。新增类以后跑一次：./gradlew updateBaselineProfiles
tasks.register("updateBaselineProfiles") {
    group = "build"
    description = "按 release 编译产物重新生成 mochi-compose 和 example 的 baseline-prof.txt"
    dependsOn(":mochi-compose:compileReleaseKotlin", ":example:compileReleaseKotlin")
    // AGP 9 内置 Kotlin 的 class 输出在 intermediates/built_in_kotlinc 下（旧的 build/tmp/kotlin-classes 已不存在，
    // 读旧路径会静默生成一个 0 行的空文件）
    val targets = listOf(
        Triple(
            file("mochi-compose/build/intermediates/built_in_kotlinc/release/compileReleaseKotlin/classes"),
            file("mochi-compose/src/main/baseline-prof.txt"),
            "ui/feice/mochi/",
        ),
        Triple(
            file("example/build/intermediates/built_in_kotlinc/release/compileReleaseKotlin/classes"),
            file("example/src/main/baseline-prof.txt"),
            "ui/feice/mochi/demo/",
        ),
    )
    doLast {
        for ((classes, out, prefix) in targets) {
            check(classes.isDirectory) {
                "找不到 release 编译产物：${classes.path}。AGP 版本变了的话，这里要跟着改到新的 class 输出目录"
            }
            val names = classes.walkTopDown()
                .filter { it.isFile && it.extension == "class" }
                .map { it.relativeTo(classes).invariantSeparatorsPath.removeSuffix(".class") }
                .filter { it.startsWith(prefix) }
                .sorted()
                .toList()
            check(names.isNotEmpty()) { "在 ${classes.path} 里没找到 $prefix 下的类，拒绝写出空文件" }
            out.writeText(names.joinToString("") { "HSPL$it;->**(**)**\nL$it;\n" })
            println("${out.path}: ${names.size} classes")
        }
    }
}

// Maven Central：四个库模块的坐标、POM 都在 gradle.properties（GROUP、POM_*）。
// javadoc 发空包：AGP 自带的 javadoc 生成读不了依赖里 Java 17 的 sealed 类会失败，Central 只要求有这个 jar。
// 有签名密钥（CI 发布时的 signingInMemoryKey）才签名，本地 publishToMavenLocal 不需要密钥
subprojects {
    plugins.withId("com.vanniktech.maven.publish") {
        extensions.configure<com.vanniktech.maven.publish.MavenPublishBaseExtension> {
            configure(
                com.vanniktech.maven.publish.AndroidSingleVariantLibrary(
                    javadocJar = com.vanniktech.maven.publish.JavadocJar.Empty(),
                    sourcesJar = com.vanniktech.maven.publish.SourcesJar.Sources(),
                    variant = "release",
                ),
            )
            if (project.findProperty("signingInMemoryKey") != null) signAllPublications()
        }
    }
}

// 公开 API 快照：四个库模块根下的 api/<模块>.api 记着所有公开签名，apiCheck 和编译产物比对，
// 改了公开 API 会失败。确认是有意的改动就跑 ./gradlew apiDump，把 .api 的 diff 和代码一起提交。
//
// BCV 自己只监听 org.jetbrains.kotlin.android 插件 ID，而 AGP 9 的内置 Kotlin 只应用
// KotlinBaseApiPlugin、不再应用它，所以插件一个任务都不注册。每个库模块应用 android-bcv-bridge
// 桥接插件（它用 BCV 自己的转储/比对任务接 AGP 的 compileReleaseKotlin 输出），
// 这里再按模块名给出上面那两条聚合入口。
apiValidation {
    // 键盘和输入法只在本地检出里有，不在就不能写进忽略列表（插件会报找不到项目）
    ignoredProjects += listOf("example", "mochi-keyboard", "mochi-ime").filter { rootProject.findProject(":$it") != null }
}

val apiValidationModules = listOf("mochi-compose", "mochi-icons", "mochi-ios", "mochi-nothing")

// 桥接插件在每个模块上注册的是 <variant>ApiDump / <variant>ApiCheck（默认 release）
tasks.register("apiDump") {
    group = "verification"
    description = "重新生成四个库模块的 api/<模块>.api 快照"
    apiValidationModules.mapNotNull { rootProject.findProject(":$it") }.forEach { module ->
        dependsOn(":${module.name}:releaseApiDump")
    }
}

tasks.register("apiCheck") {
    group = "verification"
    description = "校验四个库模块的公开 API 和 api/<模块>.api 一致"
    apiValidationModules.mapNotNull { rootProject.findProject(":$it") }.forEach { module ->
        dependsOn(":${module.name}:releaseApiCheck")
    }
}
