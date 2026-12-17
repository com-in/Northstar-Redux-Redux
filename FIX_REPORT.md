# Northstar Redux · 1.21.1 修复报告

目标分支：`com-in/Northstar-Redux-Redux:1.21.1/dev`。开始时本地、fork 和上游该分支均为 `9b256df2`。所有独立修复只推送至 fork，没有写入上游、合并默认分支、改版号、发 Release 或关闭 Issue。

## 结论

NeoForge 开发专服的 **5/5 项必测 GameTest 通过**。其中一项直接走 Create 的 `RocketContraption`、`ContraptionWorld` 和 Northstar 的 `OxygenSealerMovementBehaviour`，验证了完整舱、隔离舱、贯通缺口、无壳和无氧供给。四个星球均实际读取/生成了指定 3×3 区块。不能由此断言原玩家飞船、多人联机、大范围预生成或所有光影包已验证。

### 任务状态

自查项 NS-001 至 NS-008 没有对应的外部 Issue；NS-101 至 NS-107 已阅读上游原帖、评论与可查时间线，未查到交叉引用的 PR。**Fixed** 表示已修明确的代码原因，不等同于完整复现上游整合包；**Verified** 仅限表内实际运行的场景。

| 任务 / 优先级 | 状态 | 实际原因、修改文件与提交 | 验证及剩余风险 |
|---|---|---|---|
| NS-001 火箭假密封 / P1 | Fixed | 两条实际路径：尚未公布任何密封格时，仅有氧气即可使设备显示工作；通向火箭外界的路径只能靠超容终止。修改 MovingOxygenSealer、OxygenSealerBlockEntity/Screen 和 ProgressiveBlockSealer；`66e03966`、`b7f12b3b`。 | 真正的移动密封器在无壳或打通外壳时清空密封区域，无外泄的独立舱可密封。未取得原玩家飞船；宇航服、创造模式和大气规则独立。 |
| NS-002 移动 BFS 边界 / P1 | Verified | Create 的 ContraptionWorld 把未收录的坐标返回为空气。仅对 RocketContraption，当 BFS 实际走到局部包围盒以外时证明外泄；不把包围盒内所有格子当作舱内。MovingOxygenSealer、ProgressiveBlockSealer；`b7f12b3b`。 | 已在真实火箭局部世界测到可达外界与隔离的漏舱；包围盒偏宽会延后识别。其他移动结构保留原有容量方案。 |
| NS-003 BFS 计数 / P2 | Verified | 入队时已加入 visited，原结束判定重复计算队列且使用严格小于，可能拒绝未超容的密闭房间。改为唯一格计数、允许等于上限。ProgressiveBlockSealer；`6fdb88d1`。 | 1,152 个容量、预算、体积组合的模型检查；真专服 27 格舱以每次 1 格的检查预算：容量 27 成功、26 超容而非实锤漏气。风扇扩容顺序未改。 |
| NS-004 出口阻塞 / P2 | Verified | 出口堵死时 BFS 同步发布空集合，原供氧判定仍可 active。两个供氧器不再允许空区域激活或凭空耗氧，UI 单列堵塞状态。MovingOxygenSealer、OxygenSealerBlockEntity/Screen、ProgressiveBlockSealer、语言文件；`66e03966`。 | 专服验证堵住后清除旧密封和旧泄漏状态，修复出口后恢复；未人工核对护目镜图像。 |
| NS-005 非完整方块 / P2 | Fixed | 整类玻璃板被强制阻气，孤立细柱也等同一面墙。新增 `connected_pane_seals` 标签，按连接方向处理，保留显式标签和 SealableBlock 覆写。NorthstarTags、NorthstarTagGen、ProgressiveBlockSealer；`632b6079`。 | 96 个模型组合；真实专服验证独立玻璃板、连续玻璃面、上下半砖、楼梯、栅栏、实心门/活板门开关、通气标签和未填充 Copycats+ 半砖。转角/T/十字保守处理；基于方块的搜索图无法表示同一格内多个隔绝空腔。 |
| NS-006 移动出口方向 / P2 | Not a Bug | OxygenSealerBlock 水平朝向、动力轴在下、出口在上；两种供氧器都在本地坐标使用 UP 正确，未改。 | 真实负坐标火箭夹具上行出口正常。将来如引入可旋转出口需复查。 |
| NS-007 容量与漏气 / P2 | Fixed | 过去超出上限统一称作泄漏；现在区分已走到外部、容量不足、堵塞、初次搜索、停机和缺氧。ProgressiveBlockSealer、OxygenSealerBlockEntity/Screen、英文和简中翻译；`1d9ddac8`。 | 真实测试分辨两种结果。若先超容还未走到外界，只报告容量，不声称找到了洞。地面 RPM/风扇扩容和移动容量配置未改。 |
| NS-008 更新与缓存 / P2 | Fixed | 移动上下文被复用时可能从错误的世界注销；起始格曾跳过变更通知与耗氧统计。OxygenSealerMovementBehaviour、MovingOxygenSealer、ProgressiveBlockSealer；`5ddc0c7c`、`c6e7370e`。 | 实际移动上下文周期内重扫、拆除时清理和地面破墙/复原通过。仍有正常分 tick/冷却延迟；跨维度多飞船、掉线重连未实测。 |
| [NS-101 #216](https://github.com/Astronauts-of-Create/Northstar-Redux/issues/216) 越界 / P1 | Fixed | 1.21.1 的 FEATURES 步骤只允许在装饰区块周围一圈写入。坑盘按允许范围缩放，不在中途截断；完整旋转巢穴模板放不下则跳过；金星藤蔓及树干/装饰回调限制在同一范围。FeatureWriteArea、CraterFeature、WormNestFeature、CalorianVinesTrunkPlacer；`bf237ff1`。 | 16,128 个正负区块坐标/半径模型，另四星球运行抽样无远写。靠边坑可能变小、偏移巢穴密度可能降低；未做 Chunky 全图压测、地表接缝目视检查。 |
| [NS-102 #209](https://github.com/Astronauts-of-Create/Northstar-Redux/issues/209) 月球掉帧 / P1 | Fixed | 噪声洞穴顶最下层可能被月砂覆盖且无支撑；陨石坑装饰也可放置悬空下落方块。月球 noise_settings/moon.json 保留最底支撑，CraterFeature 不向无支撑位置放下落方块；`9bd136f4`。 | 16 个顶板厚度模型、实际月球区块生成。无 FPS 或实体数前后对照，不宣称消除了掉帧。旧区块及其他模组后续挖掉支撑不在此修复范围。 |
| [NS-103 #222](https://github.com/Astronauts-of-Create/Northstar-Redux/issues/222) Spectrum / P1 | Already Fixed Upstream | 原崩溃日志是注册时设置了不存在的 `oxygen_deprived` 属性，报告者确认上游可选属性修改解决该错误。1.21.1 基线 `9b256df2` 已含 CandleBlockMixin、CandleCakeBlockMixin、CampfireBlockMixin 修复，未重复改动。 | 其另一次“创建世界崩溃”没有证据是同一原因。未运行原 Spectrum 1.13.0 整合包。 |
| [NS-104 #177](https://github.com/Astronauts-of-Create/Northstar-Redux/issues/177) TFMG 石灰岩 / P2 | Fixed | 实际 TFMG 1.1.0e 是 `create:crushing/limestone`，本模组是 `northstar:crushing/limestone`，冲突是相同输入而非重复 ID。仅在安装 TFMG 时禁用 Northstar 竞争配方，保留沙和金星砂砾产金红石。NorthstarCrushingRecipeGen；`9dd54be9`。 | 已检依赖 JAR、生成 JSON 的条件和替代配方，专服加载 4,305 个配方。未手动走完全科技树，也未测所有 TFMG/CE 版本。 |
| [NS-105 #194](https://github.com/Astronauts-of-Create/Northstar-Redux/issues/194) 亡灵免疫 / P2 | Verified | 旧手写名单漏掉部分亡灵。寒冷/无需氧气两项标签继承 `#minecraft:undead` 并保留原有非亡灵例外；未改热免疫。NorthstarTagGen；`c5626ab0`。 | 真专服的已加载标签包含僵尸猪灵且不包含普通猪灵；另查 vanilla 1.21.1 标签未包含猪灵蛮兵。数据包仍可覆写。 |
| [NS-106 #41](https://github.com/Astronauts-of-Create/Northstar-Redux/issues/41) 光影渲染 / P2 | Confirmed | 确认星空 pass 的颜色、绑定缓冲和阶段清理缺陷。SpaceEffects 在退出时恢复颜色、VBO、阶段、姿态、混合默认值及深度写入；OculusCompat 避免缺少可选阶段名时错移后续索引。已改 `f0e5335e`。 | 对照解析到的 Iris 枚举并构建；原光影包视觉结果 **Blocked**（缺原包与客户端帧对照）。没有关闭光影或宣称通用兼容。 |
| [NS-107 #215](https://github.com/Astronauts-of-Create/Northstar-Redux/issues/215) 白天地球黑屏 / P3 | Fixed | ClientLevel.getSkyDarken 在晴朗正午是 1.0，原先再次 1−值 使表面 RGB 变为 0。PlanetRenderer 改用原生白昼系数；`f09ec4e5`。 | 数值检查正午 255、午夜 51，保留天气衰减与 alpha；未取得客户端前后截图。 |

## 构建与复现

Minecraft 1.21.1、NeoForge 21.1.230、Create 6.0.10-280，Azul JDK 21.0.13.1+2 LTS，仓库 Gradle Wrapper 9.5.0。项目忽略 `src/generated`，**干净检出须先生成数据，再打包**。

```powershell
.\gradlew.bat runData
.\gradlew.bat -PsealingGameTests runGameTestServer
.\gradlew.bat build
```

- 基线首次下载 Gradle 中途超时，续传后验证官方分发包 SHA-256。首轮成功的 build 与代码修改有时间重叠，**不是可对比的原版基准**。默认 test 任务没有 JUnit 测试；上面的 GameTest 是实际运行的 NeoForge 游戏专服测试，并非该空任务。
- 最终 `runData` 成功（6 分 54 秒，共 2,594 个资源）。有 3 条既有缺失 BiomeFilter 诊断（Venus 藤蔓及 Moon 蓝冰），不是“写入远区块”。
- 测试提交：`e023ae4a`。第一次带四维度的专服夹具 3/3 通过（6.683 秒）；增加移动提供器和异形方块后 **5/5 通过**（2.243 秒）。早期地面开口夹具因测试平坦地形遮住外侧而失败，显式腾出外侧空间后通过，未放宽断言。
- 最终 `build` 成功（6 分 8 秒）；Javadoc 存在非致命警告。正常生产 JAR：`build/libs/Northstar-Redux-Redux-0.6.6+1.21.1.jar`，11,577,614 字节，SHA-256 `e99c39253b79e9064c88ac05f84d2e3935d4b2b6063085c57e344bf4c810ccf8`。核对全部 ZIP 条目 CRC、模组版本、Mixin 插件和 120 个声明的 Mixin 类、Access Transformer、关键代码、月球生成参数、新标签、TFMG 配方条件及中英状态文本。确认未将 GameTest 类、结构或测试用世界预设打入生产包。

## 性能与兼容性

| 观测 | 未修复基线 | 修复后 | 范围 |
|---|---|---|---|
| 四维度首次各 3×3 区块 | N/A | 月球 2,104 ms、火星 1,691 ms、水星 518 ms、金星 610 ms | x=308..310，z=-184..-182，顺序同步请求，用于测试，不是 Chunky 性能对比。 |
| 同一测试存档再次读取 | N/A | 月球 360 ms、火星 316 ms、水星 334 ms、金星 324 ms | 同一坐标的再次读取，不应冒充新生成或优化幅度。 |
| 远区块写入日志 | N/A | 两轮均 0 条 | 仅上述小范围，不能外推全星球。最终 5 项测试的日志另有 12 条仅客户端类 ClientLevel 在专服加载的诊断，非世界生成报错，未致启动失败。 |
| FPS / MSPT / TPS / 峰值内存 / 下落方块实体数量 | N/A | N/A | 未测，不引用上游玩家的数字当本地数据。 |

- **已运行的组合**：NeoForge 开发专服实际加载 Create 6.0.10、TFMG 1.1.0e、Copycats+ 3.0.4、Sable 2.0.3、Flywheel、KubeJS 等；进入各维度并正常关服。仅说明此环境成功启动、加载与上述用例通过，并不为全部功能背书。观察到 Venus 秃鹫生物分类警告、Copycats 与其他模组的可选 mixin 诊断；未掩盖日志。
- **未验证矩阵**：无人类玩家/账号参与，故没有两人进服、掉线重连、飞行中的手动旋转、跨维度落地、实际多火箭和实体氧罐耗尽全流程；未启动只有最少依赖的独立整合包，也未在玩家现有整合包或生产存档上运行。风扇扩容、所有材质的仿制方块、原存档、跨维并行和大规模长时间 Chunky、光影 GPU 截图、Spectrum 原环境、Valkyrien Skies 均未单独验证。移动夹具装入真实组装后的块映射并走正式 movement tick，但不模拟玩家点组装按钮和驾驶。没有确认新的普遍不兼容结论。
- **迁移**：无注册 ID 删除、网络包格式或存档格式更改，不需迁移配置，不重生成已有月球地形。新玻璃板标签可由数据包覆写。建议先复制生产存档做升级验证，尤其是未实测的光影、移动结构和多人物品负载；对比性能需用同一种子、模组版本、区块范围和玩家路线。
