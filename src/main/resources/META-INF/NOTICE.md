# ToroHealth Continued-Unofficial Port（Forge 1.20.1 移植）

- 初版 ToroHealth：ToroCraft 与贡献者。
- ToroHealth-Continued：wbc3467（Kairost）与贡献者。
- 移植参照 [上游 1.20-fabric 分支](https://github.com/wbc3467-spec/ToroHealth-Continued/tree/88862d68aefb5f15340310c99b6abed285088a2b)。模组图标、界面边框和血条贴图沿用上游原文件。
- 此移植改写了加载入口、准星目标查找、血量追踪、浮字和血条渲染，以及配置界面。使用 Forge 事件与客户端配置，不使用上游的 Fabric 依赖。按客户端每刻收到的血量同步计算变化，无法区分同一刻内服务器上的多次变化；未迁移上游配置文件。
- 使用 GNU GPL 第 3 版，全文见 [LICENSE](LICENSE)。分发 jar 时请同时提供对应的移植源码。
