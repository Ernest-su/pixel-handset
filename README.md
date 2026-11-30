# Pixel Handset

基于 Kotlin Multiplatform 和 Compose 的中文功能机模拟器。全屏启动时播放原创像素动画，实体键盘始终可见。在桌面打开电话本后，可逐行浏览、播报、管理联系人和模拟拨号。

- [实现需求](docs/requirements.md)
- [安装、操作与构建](docs/guide.md)
- [架构及 HarmonyOS 接入](docs/architecture.md)
- [GitHub Pages 站点](https://ernest-su.github.io/pixel-handset/)

源码采用 [Apache-2.0](LICENSE)。LCD 字体基于 Noto Sans CJK，以 [OFL-1.1](FONT-LICENSE.txt) 单独授权。可使用 `tools/build_pixel_font.py` 从 Noto Sans CJK SC Regular TTC 重新生成字体，脚本依赖 Pillow 和 fontTools。
