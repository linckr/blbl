# blbl-android

一个第三方哔哩哔哩安卓 App，支持触摸、遥控，以及安卓5，适用于平板、TV、车机等设备。


## 界面预览

**推荐页**
![推荐页](./example-pic/推荐页.png)

**分类页**
![分类页](./example-pic/分类页.png)

**动态页**
![动态页](./example-pic/动态页.png)

**直播页**
![直播页](./example-pic/直播页.png)

**我的页**
![我的页](./example-pic/我的页.png)

**搜索页**
![搜索页](./example-pic/搜索页.png)

**追番**
![追番](./example-pic/追番.png)

**视频播放页**
![视频播放页](./example-pic/视频播放页.png)

## 功能概览

- 侧边栏导航：搜索 / 推荐 / 分类 / 动态 / 直播 / 我的
- 扫码登录入口
- 视频播放：Media3(ExoPlayer)，支持分辨率/编码/倍速/字幕/弹幕等设置
- 设置页：播放与弹幕偏好等

## 技术栈

- Kotlin + AndroidX + ViewBinding
- Media3(ExoPlayer)/[Ijkplayer](https://github.com/cat3399/ijkplayer)
- OkHttp
- Protobuf-lite
- Material / RecyclerView / ViewPager2

## 本 Fork（linckr/blbl）电视改造说明

本仓库基于上游 `blbl-android` 针对 Android TV（含 2GB RAM 机型）做了体验增强与稳定性加固：

- **播放器渲染与设备适配（`DevicePlaybackQuirks`）**：默认「自动（推荐）」模式下，TCL `ak30a5` 横屏 4K / HDR（`qn >= 120`）自动使用 `SurfaceView`，非 4K 与竖屏以及 TCL `tcl_m7642` 使用 `TextureView`；**手动选择的渲染视图始终优先保留**，可随时作为回退手段。
- **音量均衡与热路径优化**：内置 PCM 自适应响度均衡与软限幅，优化音频线程计算与缓冲读取，降低低功耗电视 CPU 占用。
- **杜比音频可选软解**：默认构建不包含 GPL-3.0 扩展；若目标电视未向 MediaCodec 暴露 AC-3 / E-AC-3 解码器，可在构建时按需附加 `-PenableDolbySoftwareDecoder=true` 启用 Jellyfin Media3 1.8.0 FFmpeg 软解（输出 PCM）。
- **电视端交互增强**：推荐卡片补全发布时间、四组页面支持自定义显示顺序、侧栏多账号切换与失败回滚保护、详情页新增「稍后再看」按钮、断网前置提示、滚动弹幕整数像素对齐。
- **低内存与防泄漏治理**：解耦全局播放列表闭包并补齐详情页 token 释放、`ExoPlayer` 释放时自动清理临时 `.mpd` 缓存、`<= 3GB` 内存设备自动收紧回看缓冲与弹幕位图池上限、接入 `onTrimMemory` 缓存裁切与图片降采样解码、严格区分 HTTP 错误与弹幕分片退避重试、Release 构建关闭周期性弹幕性能日志。
- **电视桌面重进与后台播放回收**：`MainActivity` 启用 `singleTask` 并配合启动页 `CLEAR_TOP | SINGLE_TOP` 消除重复实例堆叠，点播/直播共享单一活跃播放器上限，`PlayerActivity` 退后台时立即释放 `ExoPlayer` 解码器并暂停 `playurl` 定时续期，回前台自动断点恢复。

## 更新源

应用内更新检查指向本仓库 Releases：`https://github.com/linckr/blbl/releases`，仅匹配当前安装渠道 APK，不再访问上游内置直链。

## 构建与测试

环境要求：JDK 17，Android SDK（compileSdk 36）。

运行全量单元测试与调试包（默认包名后缀 `.tvtest`）：

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

可选启用本地自用杜比软解扩展（GPL-3.0）：

```bash
./gradlew :app:assembleDebug -PenableDolbySoftwareDecoder=true
```

发布包（已开启 R8 混淆 + 资源压缩）：

```bash
./gradlew assembleRelease
```

可选版本参数（本地或 CI）：

```bash
./gradlew assembleRelease -PversionName=0.1.2 -PversionCode=3
```

## GitHub Actions

仓库包含两套手动触发的工作流：

- Android Debug：手动输入 `version_name`
- Android Release：同上，额外需要签名 Secrets

需要在仓库 Secrets 中配置：

- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

## 感谢

- https://github.com/SocialSisterYi/bilibili-API-collect B站API收集整理
- https://github.com/xiaye13579/BBLL 优秀的页面设计和操作逻辑，本项目绝大部分页面和操作逻辑都是抄袭BBLL🥰
- https://github.com/bggRGjQaUbCoE/PiliPlus 部分关键功能参考了Piliplus的逻辑
- https://github.com/debugly/ijkplayer 感谢debugly大佬移植的ijkplayer
- 开源第三方B站客户端
- 群友们的详细测试与反馈

## 免责声明

> 不得利用本项目进行任何非法活动。 不得干扰B站的正常运营。 不得传播恶意软件或病毒。 此外，为降低法律风险

1. 🚫禁止在官方平台（b站）及官方账号区域（如b站微博评论区）宣传本项目
2. 🚫禁止在微信公众号平台宣传本项目
3. 🚫禁止利用本项目牟利，本项目无任何盈利行为，第三方盈利与本项目无关

代码都是codex写的，如有问题请联系https://openai.com/ 😤
