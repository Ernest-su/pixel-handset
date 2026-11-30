# 使用与构建

安装 JDK 17。Android 构建还需要 SDK Platform 35、Build Tools 34.0.0，并通过 `ANDROID_HOME` 或 `local.properties` 指定 SDK。

```bash
./gradlew :composeApp:assembleDebug
./gradlew :composeApp:desktopTest
./gradlew :composeApp:run
./gradlew :composeApp:packageUberJarForCurrentOS
```

Windows 使用 `gradlew.bat`。APK 位于 `composeApp/build/outputs/apk/debug/`，桌面包位于 `composeApp/build/compose/jars/`，可用 `java -jar 包名.jar` 启动。同一桌面包对应构建机器的操作系统和架构。

桌面以全屏启动，F11 可切换。方向键选择，Enter 确认，F1/F2 对应左右软键，F3 呼叫，F4 回桌面。应用内的模拟键盘同样支持点击。编辑号码时按 * 添加前置加号，# 删除末位。在 Android 上点击姓名栏可调出系统输入法。

Android 从系统 TTS 使用已安装的离线普通话语音。Linux 可安装 `espeak-ng`（普通话 `cmn`）。macOS 需要 Tingting，Windows 需要一个可通过 System.Speech 访问的普通话语音。设置中可关闭播报。桌面数据保存在用户主目录下的 `.pixel-handset/phone-data.txt`。

## 文档站点

```bash
python -m pip install -r requirements-docs.txt
mkdocs serve
mkdocs build --strict
```

新仓库在 Settings → Pages 中选择 GitHub Actions 作为 Source。站点工作流支持手动运行，并在主分支更新文档时自动部署。
