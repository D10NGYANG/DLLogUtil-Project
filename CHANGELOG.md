# 更新日志

## 0.3.0 — 2026-11-04

### 修复与行为变化

- 修复 Logger 注册表并发访问，保证同 tag 并发创建的一致性；日志等级跨线程可见。
- 全局等级应用到已有及后续创建的 Logger；单个 Logger 仍可覆盖等级。
- `getAll()` 返回注册表快照；移除不存在的 tag 不再发送删除事件。
- 日志流最多缓冲 1024 条，慢消费者积压时丢弃最旧消息。
- 修复 Apple 时间戳起点，以及百分号、中文和 emoji 的日志输出。

### 依赖与构建

- Kotlin 2.2.21、kotlinx.coroutines 1.11.0；公共 Flow 依赖通过 `api` 暴露。
- atomicfu 0.33.0 提供跨平台同步锁，不需要编译器插件。
- Gradle 8.14.6 安全补丁，AGP 对齐 8.11.1，依赖检查插件更新为 0.67.0。
- 保持 Java 8 字节码、Android minSdk 26 和原有平台范围。

### 验证

- 35 次跨平台测试执行通过，包括 JVM、macOS arm64、iOS arm64 模拟器、JS/Wasm 浏览器及 Node 测试。
- 所有平台制品编译通过；Android 消费应用 release/R8、JVM 消费者、Maven 元数据与配置缓存验证通过。
- Linux、macOS Intel、iOS 真机/Intel 和 Android 真机未进行运行验收；浏览器覆盖 Chromium。

[完整升级说明](docs/upgrade-0.3.0.md)。
