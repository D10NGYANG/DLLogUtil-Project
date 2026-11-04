# 升级到 DLLogUtil 0.3.0

适用于从 0.2.x 升级。公开 Kotlin API 保持不变，但以下行为与依赖需要核对。

## 更新依赖

仓库地址不变：

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        maven("https://raw.githubusercontent.com/D10NGYANG/maven-repo/main/repository") {
            mavenContent { includeGroupAndSubgroups("com.github.D10NGYANG") }
        }
        google()
        mavenCentral()
    }
}
```

```kotlin
// KMP commonMain
implementation("com.github.D10NGYANG:DLLogUtil:0.3.0")
// 纯 JVM/Java 工程可改用以下平台坐标，二者择一
implementation("com.github.D10NGYANG:DLLogUtil-jvm:0.3.0")
// 仅 Android 工程也可选择以下平台坐标
implementation("com.github.D10NGYANG:DLLogUtil-android:0.3.0")
```

## 日志采集缓冲有界

0.2.x 使用近乎无上限的缓冲。0.3.0 最多缓冲 1024 条待消费日志；订阅者处理过慢时丢弃最旧消息，保留较新的消息，不阻塞日志调用。

依赖“每条日志必达”的应用需要自行设计持久化和背压机制；本库的数据流不提供审计日志的可靠交付保证。无订阅者时仍不保留历史消息，平台打印与数据流采集的等级规则不变。

## 全局等级影响后续 Logger

```kotlin
LoggerFactory.setGlobalLogLevel(LogLevel.INFO)
val logger = LoggerFactory.create("Network") // 现在继承 INFO
logger.i { "Connected" }
```

0.2.x 的全局设置只修改已有 Logger。0.3.0 保存默认等级，并用于后续创建；每次全局设置仍会覆盖已有 Logger 的等级。需要关闭某个标签时，在全局设置之后显式设置 `LogLevel.NONE`。

## 注册表快照与并发

同一 tag 的并发创建返回同一个已注册实例；移除后重新创建会得到新实例。`getAll()` 返回调用时的注册表快照，后续新增、删除不会改变该 Map；其中的 Logger 仍是共享对象。若界面需要最新列表，请重新调用 `getAll()`，不要依赖旧 Map 自动变化。移除不存在的 tag 不再发送删除事件。

## Apple 日志

时间戳修正为 Unix epoch，不再出现错误日期；中文、emoji 和 `%`、`%@`、`%s` 等消息内容按原文输出，不作为格式指令执行。

## 依赖与兼容范围

- 使用 Kotlin 2.2.21 编译，建议消费者使用 Kotlin 2.2.21 或兼容的新版本；Native/JS/Wasm 消费端应按各自编译器兼容规则验证。
- kotlinx.coroutines 更新为 1.11.0，并通过 `api` 暴露公共 Flow 类型。消费者可自行管理兼容版本；普通 Gradle 冲突解析会选择满足依赖关系的版本，本库不使用强制锁版本。强制降级不在兼容保证内。
- 协程 1.11.0 改变 JS/WasmJS 的未传播异常处理和 WasmJS Promise 互操作；使用这些功能的应用应对照[官方变更](https://github.com/Kotlin/kotlinx.coroutines/releases/tag/1.11.0)检查。
- 运行时增加 atomicfu 0.33.0 用于跨平台同步锁，无需消费者配置 atomicfu 编译器插件。
- JVM 字节码仍为 Java 8；Android minSdk 26、compileSdk 36；原有平台制品继续提供。
- 源码构建工具为 Gradle 8.14.6、Kotlin 2.2.21、AGP 8.11.1，Gradle 运行使用 JDK 21。这是本库源码构建组合，不要求消费者机械复制所有构建工具版本。

## 升级检查

1. 更新版本并确认依赖解析正常，尤其是协程的强制约束。
2. 检查初始化阶段设置全局等级后，后续 Logger 是否会输出更多平台日志。
3. 确认采集链路可以接受慢消费者场景下丢弃旧消息。
4. 需要实时列表时重新获取注册表快照。
5. 对使用的 Native/JS/Wasm 目标运行应用回归。

构建和测试覆盖详见[验证记录](verification-2026-11-04.md)。
