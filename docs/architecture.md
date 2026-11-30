# 架构与扩展

| 源集 | 职责 |
| --- | --- |
| commonMain | 手机状态、电话本格式、功能入口、像素字体资源和 Compose UI |
| androidMain | Activity 全屏、SharedPreferences、Android TextToSpeech |
| desktopMain | Compose Window、键盘和全屏切换、原子替换本地文件、系统语音 |
| commonTest | 开机、导航、播报触发和联系人保存失败的回归测试 |

新功能增加一个 `Screen`，在 `features` 注册入口，在共享状态机和 LCD 组件接入该功能。键盘、软键和宿主接口可继续复用。

HarmonyOS 接入需选定支持 OHOS target 的 Compose 发行版并验证资源、中文输入法和键盘事件。宿主提供全屏窗口、时钟、语音及存储，再组装共享 UI。项目当前配置 Android 和桌面 JVM 两个目标。Android 应用 ID 和共享 Kotlin 包均为 `ernest.pixelhandset`。
