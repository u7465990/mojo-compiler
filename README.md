# MoJo Compiler

一门小型教学语言 **MoJo** 的完整编译器管线，用 **ANTLR4 + Java** 实现，按 Appel《Modern Compiler Implementation in Java》的组织方式拆成 6 个相邻阶段。

```
MoJo 源码 ──► ①Scanner ──► ②Parser/AST ──► ③Semant ──► ④Translate ──► ⑤Codegen ──► ⑥RegAlloc ──► 目标代码
              词法分析      语法分析      类型检查     IR 翻译      指令选择       寄存器分配
```

> 源于 ANU COMP4712 编译器课程实践。前端（词法/语法/语义）与中间表示完整以源码实现；后端指令选择与寄存器分配在早期阶段由课程提供的 `lib/mojo.jar` 参考实现驱动，后期逐步以源码覆盖。

## 各阶段完成度

| 阶段 | 目录 | 内容 | 状态 |
|------|------|------|------|
| 1. 词法分析 | `p1-scanner/` | ANTLR `MojoLexer.g4`（ID/数字/字符/字符串/注释），约 290 个测试对 | 完成，可独立构建 |
| 2. 语法分析 + AST | `p2-parser/` | `MojoParser.g4`（34 规则）+ 约 70 个 AST 节点类 + `AbsynVisitor`（677 行），77+ 测试 | 完成 |
| 3. 语义分析 | `p3-semant/` | `absyn` + `semant` 双包 visitor，类型检查（含 Byte/Null/Refany、方法重载检查） | 完成，部分 visitor 仍有 TODO |
| 4. IR 翻译 | `p4-translate/` | `Translate/`（Frag/Frame/Temp/Tree）+ `Canon/`（线性化）+ `interp/`（解释器） | 完成 |
| 5. 指令选择 | `p5-codegen/` | `x64/`、`AArch64/`、`Mips/` 后端 + `Assem/`、`FlowGraph/`、`Graph/` 骨架 | 主体完成，`x64/Codegen` 存在 TODO |
| 6. 寄存器分配 | `p6-regalloc/` | 核心 `RegAlloc/Color.java`（迭代寄存器合并 IRC），含 Liveness、Mips 后端 | 主体完成，`Color.java` 的 coalescing/spill 为 TODO |

**如实说明**：阶段 5/6 的 `// TODO` 是未完成的扩展点（coalescing、spill、部分 x64 指令选择），本仓库按课程完成度原样提交。

## 构建与测试

每个 `pN-*` 目录独立可构建，均为纯 `make` + `javac` + ANTLR。

```bash
# 阶段 1（只依赖 antlr jar，可直接构建）
cd p1-scanner && make build && ./grade.sh

# 阶段 2-6（需 lib/mojo.jar 提供前端，见下方说明）
cd p2-parser && make && ./grade.sh

# 查看语法树（阶段 2）
./grun.sh prog '程序源码...'

# 运行 MoJo 程序（阶段 4+，含解释器）
./interp.sh prog.mj
```

### 依赖说明

- **ANTLR**：各 `lib/` 下已附带 `antlr-4.13.2-complete.jar`（ANTLR 官方发行版，MIT 许可）。
- **`lib/mojo.jar`（未包含）**：阶段 2-6 的 `Makefile` 第一条依赖是课程提供的参考前端。因其为课程方版权材料，本仓库未包含；若需要完整构建阶段 2-6，需自行提供对应阶段的前端 jar（或用阶段 1-4 的源码输出自行编译替代）。

## 目录结构

```
mojo-compiler/
├── p1-scanner/    # 词法分析 (ANTLR lexer + 测试)
├── p2-parser/     # 语法分析 + AST (parser + absyn + visitor)
├── p3-semant/     # 语义分析 (类型检查)
├── p4-translate/  # IR 翻译 + 线性化 + 解释器
├── p5-codegen/    # 指令选择 (x64/AArch64/Mips)
└── p6-regalloc/   # 寄存器分配 (IRC + Liveness)
```

## 致谢

- [ANTLR](https://www.antlr.org/)
- Appel, *Modern Compiler Implementation in Java*（课程主干教材）
