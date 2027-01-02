# CHANGELOG

## 0.1.2（linckr/blbl 生命周期与后台播放回收加固，2027-01-02）

### 电视端防堆叠与后台泄漏修复
1. 为 `MainActivity` 设置 `android:launchMode="singleTask"`，并在 `SplashActivity` 跳转时附加 `FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_SINGLE_TOP`，解决电视桌面反复重进 App 时首页与播放器多实例堆叠的问题
2. 新增点播与直播共享的单一活跃播放器栈组（`active_player`，上限 1），避免异常路径同时残留多个 `PlayerActivity` / `LivePlayerActivity`
3. 强化 `PlayerActivity` 退后台清理：`onStop()` 时立即取消 `playUrlAutoRefresh` 定时续期，并在使用 `ExoPlayerEngine` 时立即释放后台解码器（`onStart()` 回到前台自动从断点恢复播放并重新调度续期），杜绝后台静默重载视频流与硬件解码器占用

## 0.1.2（linckr/blbl 电视改造与稳定性加固，2026-12-29）

### 电视端功能与体验改造
1. 新增自适应 PCM 音量均衡（`AdaptiveVolumeBalancer` / `VolumeBalanceAudioProcessor`），并优化音频热路径（消除逐采样 `Math.pow` 与双重缓冲读取）
2. 补全推荐与列表卡片的发布时间显示
3. 支持首页、分类、直播、我的四组页面自定义显示顺序
4. 优化侧栏多账号展示与一键切换，增加切号前会话探活及持久化失败三方原子回滚
5. 视频详情页新增「稍后再看」按钮；点击视频/详情前增加网络可用性提示
6. 滚动弹幕缓存绘制采用整数像素对齐并关闭二次双线性过滤，改善暗场拖影模糊；统一播放器与设置页弹幕透明度选项文案
7. 应用内更新源切换为 `linckr/blbl` GitHub Releases，并按安装渠道筛选匹配 APK
8. 新增可选 Gradle 参数 `-PenableDolbySoftwareDecoder=true`（默认关闭），按需集成 Jellyfin Media3 1.8.0 FFmpeg 扩展软解 AC-3 / E-AC-3

### 可回退性、防泄漏与稳定性治理
1. 收口机型渲染适配至声明式 `DevicePlaybackQuirks` 注册表（自动模式下 TCL `ak30a5` 横屏 4K/HDR 走 `SurfaceView`、非 4K/竖屏与 `tcl_m7642` 走 `TextureView`），并确保**用户手动选择的渲染视图始终优先**，随时可回退；同步修复动态切换渲染视图后触摸手势的宽高引用
2. 拆开通用 HTTP 二进制请求校验与弹幕空分片处理：`BiliClient.getBytes` 默认严格校验 2xx，弹幕接口显式放行 HTTP 304 空体；新增 `DanmakuSegmentRetryPolicy` 对瞬时网络错误做有限次退避重试（`5s -> 15s`，最多 3 次）
3. 解除 `PlayerPlaylistStore` 续页闭包对宿主 Fragment / Activity 的隐式引用，并补齐 `VideoDetailActivity` 退出时对自有 `playlistToken` 的回收
4. 修复 `ExoPlayerEngine.release()` 遗留 `cache/blbl_seamless_dash_*.mpd` 临时文件与未清空监听器的问题；针对 `<= 3GB` 内存电视将回看缓冲由 50s 收紧至 15s
5. 修复弹幕 `CacheManager` 清理时待回收队列未 `recycle` 与 `DanmakuPlayer` 跨线程移除 `Choreographer` 回调及自线程 `join` 问题；按堆内存自适应限制弹幕位图池上限，并在 Release 构建关闭 3 秒周期性 `DanmakuPerf` 日志
6. 为 `ImageLoader` / `EmoteBitmapLoader` 接入 `Application.onTrimMemory` / `onLowMemory`、目标尺寸 `inSampleSize` 降采样解码、弱引用持有视图与共用 URL 规范化
7. 为诊断工具 `MainThreadWatchdog` 增加 1MB 日志上限与 `stop()`，为 `MemoryProbe` 增加 `stop()`；对齐并补全全量单元测试（123 项全部通过，已在 Redmi `22081212C` 与 TCL `ak30a5` 电视实机验收）

## 0.1.29

1. 增加直播SC显示
2. 增加无缝切换清晰度功能
3. 增加播放器自定义快捷键长按支持
4. 调整评论面板布局、用户等级显示
5. 支持搜索历史单条长按删除，修复搜索页面滑动及空结果焦点问题
6. 完善 IjkPlayer 内核支持，升级到ffmpeg7并修复缓存无效的问题
7. 其余零散修改

## 0.1.28

1. 修复分区报错的问题

## 0.1.27

1. 修复字幕接口出错的问题
2. 修复 App 接口的一些问题
3. 增加 1.75 倍速
4. 调整缩略图显示逻辑

## 0.1.26

1. 修复0.1.25的一些问题
2. 仅允许自动更新检查在冷启动时触发
3. 切换到 App 接口前增加必要检查
4. 更新弹窗支持切换版本

## 0.1.25

1. 初步支持 Web/App 接口切换（首次切换必须重新登陆！）
2. 增加空降助手提交功能
3. 支持多账号登录与账号切换
4. 增加主动切换视频时显示标题
5. 修复直播弹幕异常抖动
6. 调整一些样式，修复一些bug
7. 其余零散修改

## 0.1.24

1. 修复 0.1.22 升级到 0.1.23 后部分设备无法启动的bug
2. 折叠过长简介

## 0.1.23

1. 修复 IjkPlayer 不定时卡死、seek 卡住和进度条回弹等问题
2. 修复视频卡片长按不显示操作按钮
3. 直播播放器增加 UP 主关注卡片
4. 自定义页来源增加搜索
5. 历史页支持显示直播内容
6. 重构搜索页
7. 增加更新日志提示
8. 修复切换主题导致应用退出的问题
9. 修复焦点框被切割的问题
10. 其余零散修改

## 0.1.22

1. 修复 IjkPlayer 播放器 seek 异常的 bug
2. 丰富视频卡片长按行为，稍后再看、详情、UP 主页或不感兴趣
3. 视频列表支持加载更多内容
4. 首页、分类、直播、我的页面自定义显示 tab
5. 评论显示点赞数，看图允许放大
6. 播放器增加更多配置项
7. 修复视频时长识别、头像过大崩溃、页面刷新位置异常等问题
8. 增加经典主题

## 0.1.21

1. 新增自定义页，支持将推荐、分类、动态、直播与“我的”中的内容按需组合到独立入口
2. 支持配置导入/导出
3. 重构播放器设置与交互：支持进度条缩略图、缓冲动画与更多触摸手势；增加更多自定义快捷键功能和弹幕配置
4. 播放器内增加 UP 主卡片和关注按钮、一键三连；历史记录与稍后再看支持显示进度
5. 完善续播、播放下一个与播放模式逻辑，支持播放完成后重新播放
6. 完善风控与弹幕兜底逻辑；修复评论区图片过大、续签 CDN、协程异常、页面恢复等导致的崩溃问题
7. 其余零散修改

