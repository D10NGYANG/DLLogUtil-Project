# 更新与验证记录

日期：2026-11-04。本文记录 0.3.0 的功能与构建验收；发布信息见 [更新日志](../CHANGELOG.md)。

## 最终版本

- Gradle 8.14.6；wrapper JAR、脚本、分发 SHA-256 同步更新。
- Kotlin 2.2.21；AGP 8.11.1（从 8.12.0 主动对齐 Kotlin 官方兼容范围）。
- kotlinx.coroutines 1.11.0，以 api 暴露；测试模块使用同版本 coroutines-test。
- versions 插件 0.67.0，新插件 ID，使用内建 rejectPreReleases，删除旧版本判断函数。
- 新增 implementation 依赖 atomicfu 0.33.0，仅用于跨平台同步锁；不引入编译器插件。其元数据的 Kotlin 偏好版本为 2.2.21，最终所有目标已编译验证。同步的公共工厂 API 无法直接改用挂起 Mutex，也没有覆盖所有现有目标的 common 标准库锁，使用官方库避免手写平台锁。
- 保持 Foojay 1.0.0、Gradle JDK 21、Java 8 字节码、compileSdk 36 和 minSdk 26。
- 删除未使用 targetSdk catalog 项，保留测试生成的 JS/Wasm Yarn 锁文件。

## 行为修复

1. Apple 日志使用固定 `%@` 格式与显式 `NSString.create` 桥接。仅传 Kotlin String 给 `%@` 会崩溃，使用 `%s` 则在本机产生乱码；最终版本已经真实运行确认中文、emoji、百分号原样输出。
2. Apple 时间从 Unix epoch 转换，不再使用 2001 年起点。
3. 注册表所有读写和全局等级修改在同一个锁内完成；getAll 返回 map 快照。
4. miniLevel 通过 MutableStateFlow 保证跨线程读写可见性，保留原属性 API。
5. 全局等级覆盖已有 Logger，后续新 Logger 继承；单个 Logger 仍可覆盖。
6. 日志流缓冲 1024 条，慢订阅者积压时 DROP_OLDEST；不保证持久化或完整审计记录。
7. 本地发布路径支持 localMavenRepository 参数，便于隔离验证 Maven 产物。

## 自动化测试结果

共 35 次测试执行，0 失败、0 错误。跨平台重复执行同一 commonTest 用例，并非 35 个不同场景。

| 任务 | 执行数 | 结果 |
| --- | ---: | --- |
| iosSimulatorArm64Test | 5 | 通过 |
| jsBrowserTest | 4 | 通过 |
| jsNodeTest | 4 | 通过 |
| jvmTest | 5 | 通过 |
| macosArm64Test | 5 | 通过 |
| wasmJsBrowserTest | 4 | 通过 |
| wasmJsNodeTest | 4 | 通过 |
| wasmWasiNodeTest | 4 | 通过 |

覆盖：同 tag 并发创建返回相同实例；并发创建、删除、等级修改、快照遍历；全局等级继承和单独覆盖；无订阅时惰性求值、订阅与取消；慢消费者缓冲溢出；Apple epoch；平台日志特殊字符。

macOS 另外直接捕获原生测试进程 stderr，断言包含完整 `中文🙂 100% %% %d %@ %s`，退出码为 0。

## 构建与消费验收

- Android release AAR 成功。
- JVM、JS、WasmJS、WasmWASI、Linux x64/arm64、macOS x64/arm64、iOS arm64/simulator arm64/x64 均成功编译。
- 12 个平台模块及根 KMP 模块共 13 个发布模块成功写入隔离本地仓库；逐个核对 API variant 的协程依赖。
- 临时 JVM 消费者只声明 DLLogUtil，即可编译访问 SharedFlow、启动收集协程并收到日志。
- 消费者显式声明 coroutines 1.10.2 时，正常解析到本库所需 1.11.0 并运行成功。当前没有比 1.11.0 更新的稳定版，未伪造“更高版本已验证”的结论。
- 临时 Android 消费应用只声明 DLLogUtil，通过 release 构建及 R8 压缩。
- 独立 Gradle 用户目录下，help 与 compileKotlinJvm 成功，配置阶段重新执行且禁用配置缓存。
- dependencyUpdates 成功；相同 JVM 测试与依赖检查命令再次执行确认 `Configuration cache entry reused`。
- git diff --check 通过。

## 可复用命令

```sh
./gradlew :DLLogUtil:jvmTest :DLLogUtil:macosArm64Test :DLLogUtil:jsNodeTest :DLLogUtil:wasmJsNodeTest :DLLogUtil:wasmWasiNodeTest
# CHROME_BIN 必须指向独立 Playwright Chromium/headless-shell，避免默认启动日常 Chrome。
CHROME_BIN=/path/to/playwright/chrome-headless-shell ./gradlew :DLLogUtil:jsBrowserTest :DLLogUtil:wasmJsBrowserTest
./gradlew :DLLogUtil:assembleRelease :DLLogUtil:publishAllPublicationsToLocalRepository -PlocalMavenRepository=/tmp/dllogutil-verified-maven
./gradlew :DLLogUtil:jvmTest dependencyUpdates
```

iOS 用独立临时 iPhone 17 / iOS 26.5 设备运行 iosSimulatorArm64Test，finally 关闭并删除设备，已验证无残留。浏览器使用 Playwright Chromium headless shell，测试运行器已结束其进程；未启动日常 Chrome。

## 边界与剩余风险

- Linux 仅编译/发布验证，本机 Docker daemon 未运行；没有 Linux 运行时测试。macOS Intel、iOS Intel 和 iOS 真机没有运行验收。
- Android 验证 AAR 与消费者 R8 构建，未在真机/模拟器上运行 Logcat 验收。
- 浏览器运行只覆盖 Chromium，没有 Safari/Firefox 实机验收。
- KGP/AGP 仍报告部分配置阶段解析及 Gradle 9 弃用警告；目前保留 Gradle 8，不通过绕过校验掩盖它们。
- npm 安装提示 KGP 测试工具链中旧 glob/inflight/rimraf 的维护警告；这些是浏览器测试传递工具依赖，不是库 API，未进行未经验证的强制替换。未完成全量传递依赖 CVE 审计。
- 日志条数有界不等于字节数有界：单条超大消息仍会占用相应内存。
