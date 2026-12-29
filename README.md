# ForagerBee

多引擎、多维张量 DMA 引擎（Chisel/Scala），hive NPU 中 Queen 调度器的 DMA 设备。

## 简介

ForagerBee 通过 Queen 的寄存器接口接收命令，按 shape / 独立 stride / 源裁剪 / padding 读写张量，经 completion 端口回传完成与错误。

- 操作：COPY、TRANSPOSE、PERMUTE、IM2COL、SCATTER、GATHER、TILE2LINEAR、LINEAR2TILE（后两者展开为 4D COPY）。
- 数据格式：FP32 / FP16 / BF16 / INT8 / INT16 / INT32 / INT4 同格式搬运；可选浮点格式转换（`enableConversion`，仅 FP32/FP16/BF16 之间，COPY/IM2COL）；MX 量化（浮点 → MXE4M3 / MXE5M2，仅 COPY）。
- 顶层 `ForagerBee` 例化 Queen 的 `QueenDsaRegIf`（native beat：WRITE1 / WRITE2 / READ / RUN）与 `QueenDsaCompletion`，提供 `deviceIdle`、四相 flush、中断与 APB3 调试口；内部 `FbCore` 为 Stream 核心（`FbDispatcher` + 1..4 个 `FbEngine`，每引擎独立读写通道）。默认配置：2 引擎、`dataWidth=128`、`addressWidth=40`、`maxDims=5`，全部编译期参数见 `ForagerBeeConfig.scala`。

## 依赖

- JDK 17、sbt 1.10.1、Scala 2.13.18、Chisel 7.13.0；仿真测试需 Verilator 与 liblz4。
- `io.github.hive-glaxy::hive-utils:0.2.0`、`io.github.hive-glaxy::queen:0.2.0`（`build.sbt` 中固定版本），发布在 GitHub Packages；即使仓库公开，解析仍需令牌：`sbt` 通过环境变量 `GITHUB_TOKEN` 访问（CI 使用 `secrets.GITHUB_TOKEN`）。已发布到本地 `~/.ivy2/local` 时可离线解析。
- 若需跟随上游版本，可改为 `"latest.release"` 或版本区间（如 `"0.2.0+"`、`"[0.2.0,0.3.0)"`），但这些组合未经本仓库测试，发布前请保持固定版本。

## 构建

```bash
GITHUB_TOKEN=$(gh auth token) sbt -batch Test/compile
```

## 冒烟测试

CI（push 到 `main`、tag `v*`、PR）先执行 `Test/compile`，再运行 Verilator 仿真冒烟套件（约 1 分钟）：

```bash
sbt -J-Xmx6G -batch "testOnly hive.foragerbee.ForagerBeeRegSpec"
```

其余套件：`hive.foragerbee.ForagerBeeSpec`（elaboration 守卫与功能仿真）、`hive.foragerbee.ForagerBeeByteSpec`（字节读写/转换通路）。

## RTL 生成

```bash
sbt "runMain hive.foragerbee.ForagerBeeElaborate"
```

仅发射默认交付配置一套到 `verilog/`（先清空目录，再生成 `Fb_ForagerBee.sv` 及全部子模块、`filelist.f`，并打包为 `ForagerBee_rtl.zip`）。`verilog/` 中的 RTL 为随仓库交付的产物，请勿手工修改。

## 设计文档

`doc/spec.md` —— ForagerBee DMA 硬件规格（v6.2.0），含功能清单（FB-Fxxx）、架构、寄存器映射、数值限制与验证状态。文档 1.4 节中的源码路径仍为拆分前的 monorepo 布局，请对应到 `src/main/scala/hive/foragerbee/`。

## 发布

推送 `v*` tag 触发 CI 的 `publish` 任务，发布到 GitHub Packages（需 `packages: write` 权限的 `GITHUB_TOKEN`）；版本号取自 `build.sbt` 的 `version`，tag 应与之对应（如 `v0.2.0`）。本地使用可执行 `sbt -batch publishLocal`，发布到 `~/.ivy2/local`。
