# DLLogUtil 依赖检查与合并调整方案

核对日期：2026-11-04。以下保留原始调查与方案；后续已按保守路线完成实施，结果见 [更新验证记录](verification-2026-11-04.md)。

## 结论与版本清单

| 项目 | 当前 | 核实的新版/候选 | 建议 |
| --- | --- | --- | --- |
| Gradle | 8.14.4 | 8.14.6；最新主线 9.8.2 | 必须优先升级到 8.14.6，处理已公开高危漏洞，不需要迁移到 9.x |
| Kotlin/KGP | 2.2.20 | 同系列 2.2.21；最新 2.4.21 | 优先 2.2.21，包含 Native 死锁、Safari/Wasm、JS 和配置缓存修复 |
| kotlinx.coroutines | 1.10.2 | 1.11.0 | 值得升级，并改为 api 声明；不是已证明本项目触发的紧急漏洞修复 |
| AGP | 8.12.0 | 可选 8.13.2；仓库最新稳定 9.5.0 | 不能与 Kotlin 独立选版，见下方两条路线 |
| ben-manes versions plugin | 0.52.0 | 0.67.0 | 可选、独立批次；迁移文档包含任务 API/插件入口等变化，不能视作无条件替换版本 |
| Foojay resolver | 1.0.0 | Plugin Portal 最新仍为 1.0.0 | 保持 |
| Gradle daemon JDK | JetBrains 21 | 本次未核查具体安装补丁号 | 保持主版本 21，具体安全补丁由构建环境维护 |
| JVM toolchain/字节码 | 8 / 1.8 | 无升级需求 | 保持消费者 Java 8 兼容性，与运行 Gradle 的 JDK 21 不冲突 |
| Android SDK | compileSdk 36 / minSdk 26 | 无功能驱动的升级需求 | 保持；catalog 的 android-targetSdk=34 未使用，可删除，不据此判断库需要满足应用商店 targetSdk 升级政策 |

## 必须优先处理：Gradle 安全补丁

官方 8.14.6 release notes 列出三项 high 级别漏洞，三项公告均明确受影响版本为 `< 8.14.6, 9.0.0 to 9.8.0`，修复版本为 `8.14.6, 9.8.1`，因此当前 8.14.4 在受影响范围内。

- [Worker 到 daemon 通道未认证反序列化](https://github.com/gradle/gradle/security/advisories/GHSA-mvvg-497x-hmj8)
- [Client 到 daemon 认证前反序列化](https://github.com/gradle/gradle/security/advisories/GHSA-xwqc-3h47-hg64)
- [SSL 失败后仓库处理可能暴露构建于恶意构件](https://github.com/gradle/gradle/security/advisories/GHSA-j5m7-59rp-24f5)
- [8.14.6 发布说明](https://docs.gradle.org/8.14.6/release-notes.html)

实施时通过 wrapper 任务更新分发版本、脚本和 JAR，补充官方 distributionSha256Sum，避免只改 URL 后留下很旧的 wrapper 脚本。重新检查构建与配置缓存；不执行发布。

## Kotlin 与 AGP 必须作为组合处理

[Kotlin 官方兼容表](https://kotlinlang.org/docs/gradle-configure-project.html)列出：

- Kotlin 2.2.20–2.2.21：Gradle 7.6.3–8.14，AGP 7.3.1–8.11.1。
- Kotlin 2.3.20–2.3.21：Gradle 7.6.3–9.3.0，AGP 8.2.2–9.0.0。

当前 AGP 8.12.0 超出 2.2.20 的完整支持范围。这不等于已复现不兼容：上一轮未验证 Android 构建，而其他五个目标通过编译。

保守路线（优先考虑）：Kotlin 2.2.21 + Gradle 8.14.6 + coroutines 1.11.0。若要求回到官方完整支持矩阵，AGP 调整为 8.11.1：这是主动降级对齐，并非版本升级。[AGP 8.11](https://developer.android.com/build/releases/past-releases/agp-8-11-0-release-notes)支持 compileSdk 36，最低 Gradle 8.13、JDK 17。应先验证 Android release 构建和消费者，再决定是否采用此降级；不把当前越界组合说成必然失败。

向前升级路线：Kotlin 2.3.21 + AGP 8.13.2 + Gradle 8.14.6 + coroutines 1.11.0。[AGP 8.13.2](https://developer.android.com/build/releases/past-releases/agp-8-13-0-release-notes)明确包含 Kotlin 2.3 所需 R8 支持。但 [Kotlin 2.3](https://kotlinlang.org/docs/whatsnew23.html)提高 iOS/tvOS 默认最低版本、降低 Intel Apple 目标支持等级；下游 Kotlin 元数据、Native klib、Wasm 运行环境也要验证。需要先明确消费者基线，不能只因版本新就替代保守路线。

暂缓 Kotlin 2.4.21 + AGP 9.x + Gradle 9.x 的整体迁移：现有 com.android.library + androidTarget 配置需迁移到 Android KMP library 插件，还需检查发布坐标/variants 和 Apple 目标。当前 [Native 支持表](https://kotlinlang.org/docs/native-target-support.html)仍列出 iosX64，macosX64 处于弃用清单；不要把早期“计划移除”的发布说明误读成所有 Intel Apple 目标均已删除。

## 协程升级的具体收益与风险

[1.11.0 发布说明](https://github.com/Kotlin/kotlinx.coroutines/releases/tag/1.11.0)列出 SharedFlow 在订阅者和发送者同时取消时进入非法状态的修复。本库使用 SharedFlow，升级有相关收益；不过当前主要发送方式是 tryEmit，不能据此声称已复现该上游问题。

1.11.0 也改变 JS/WasmJS 未传播异常的处理方式，并调整 WasmJS Promise 互操作。应在消费端验证取消、异常和收集行为。此升级不会修复本库自己的无界缓冲、注册表竞争或全局等级语义。

[Maven 发布元数据](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-core/1.11.0/kotlinx-coroutines-core-1.11.0.module)确认 Kotlin stdlib 要求 2.2.20，并提供本库当前各目标所需 variants，包括 iosX64、macosX64、linuxArm64、wasmJs、wasmWasi。最终消费端兼容性仍需构建验证。

## 与上轮审查合并的实施顺序

1. 安全与确定性修复：Gradle 8.14.6；Apple 固定 NSLog 格式串与 Unix epoch；协程改 api。加相应小范围回归测试。
2. 共享状态正确性：Logger 注册表所有访问统一同步、getAll 返回快照、等级读写可见性；保存全局默认等级并让新实例继承；日志缓冲改为有限容量并明确溢出策略。不要通过每条日志启动协程转移积压问题。
3. 依赖更新：Kotlin 2.2.21、coroutines 1.11.0；按上面两条路线处理 AGP。测试依赖仅 commonTest 加 kotlin("test")，需要协程调度/取消测试时再加与运行库同版本的 kotlinx-coroutines-test。
4. 可选工具维护：单独迁移 versions plugin 至 0.67.0、验证 dependencyUpdates 和配置缓存，去掉未使用 targetSdk catalog 项；Foojay、JDK 主版本和 JVM target 保持。
5. 发布前验收：全目标编译；并发创建/删除/遍历、全局等级、惰性消息、慢消费者/取消；Apple 百分号消息与固定时间；标准源码构建；只依赖本库的消费工程及自行指定更高协程版本的消费工程；Android release/R8；JS/Wasm 运行；发布到隔离本地仓库核对元数据和坐标。远程发布另行执行。

更小的首批方案：仅执行第 1 批，不把 Kotlin/AGP 主线迁移混进故障修复。

## 其他官方来源

- [Kotlin 2.2.21 修复清单](https://github.com/JetBrains/kotlin/releases/tag/v2.2.21)
- [Kotlin 最新 2.4.21](https://github.com/JetBrains/kotlin/releases/tag/v2.4.21)
- [Gradle 当前版本 API](https://services.gradle.org/versions/current)
- [AGP 仓库元数据](https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/maven-metadata.xml)
- [AGP 9.0 迁移说明](https://developer.android.com/build/releases/agp-9-0-0-release-notes)
- [versions plugin 0.67.0](https://github.com/ben-manes/gradle-versions-plugin/releases/tag/v0.67.0)
- [该版本迁移与兼容文档](https://github.com/ben-manes/gradle-versions-plugin/blob/v0.67.0/README.md)
- [Foojay 插件版本](https://plugins.gradle.org/plugin/org.gradle.toolchains.foojay-resolver-convention)

## 验证边界

本轮核对项目配置、官方发布说明、安全公告、兼容表及发布元数据。未实际更新版本或试编译新组合，未做全量传递依赖 CVE 扫描，不宣称除上述公告外不存在漏洞。上一轮旧版本构建通过不能替代新版本验收。
