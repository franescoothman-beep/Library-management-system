# 任务计划（工作记忆）

## 总体目标

完成《简易图书馆管理系统》面向对象课程设计：按指导书六个实训阶段逐步迭代，每一阶段都做到可编译、可运行、可测试，并**分阶段提交、推送 GitHub、打里程碑标签**；最终按评分表提交：

1. 完整系统源代码（Git 仓库链接 / ZIP）
2. 课程设计报告（WORD，结构完整、图文并茂）
3. 系统演示视频（5–8 分钟，MP4）

## 当前阶段

**实训 2：数据存储实现** —— ✅ 已完成（里程碑 `stage2-storage`，2026-12-19）；下一步：阶段 3 集合优化与泛型应用（待用户确认开始）

## 阶段清单

- [x] 阶段 0：任务分析、六阶段计划、仓库与工程初始化
- [x] 阶段 1：项目基础框架搭建（model 层：LibraryItem / Book / User 体系 / 接口 / 枚举 / 规则 / 测试 / 演示 / 文档）
- [x] 阶段 2：数据存储实现（轻量三层、JSON 持久化、备份恢复、重启可恢复、失败回滚）
- [ ] 阶段 3：集合优化与泛型应用（List/Map/Set、泛型仓储、搜索排序、续借、借阅历史）
- [ ] 阶段 4：异常处理与系统健壮性（自定义异常体系、校验、日志、边界测试）
- [ ] 阶段 5：多线程与并发处理（锁、线程池、并发借还测试）
- [ ] 阶段 6：系统整合、界面优化与项目报告撰写（登录与角色菜单、Word 报告、5–8 分钟 MP4、v1.0 发布）

## 实训1 子任务

- [x] 1-1 研读 `实训1.doc` 与评分表，输出《项目开发计划》
- [x] 1-2 初始化 Maven 工程 `library` 与包 `model`
- [x] 1-3 实现 `LibraryItem`、`BookCategory`、`IBorrowable`、`IReturnable`
- [x] 1-4 实现 `Book`（借阅、归还、逾期、罚款规则）
- [x] 1-5 实现 `User`、`Student`、`Teacher`、`Librarian`
- [x] 1-6 编写 JUnit 5 单元测试与 `Stage1Demo` 演示程序
- [x] 1-7 本地 `mvn test` / 打包 / 运行演示，全部通过（56 个测试通过，演示输出与规则一致）
- [x] 1-8 完善 README、实训1设计说明，分步提交并推送，打 `stage1-framework` 标签

## 实训2 子任务（2026-12-19 完成）

- [x] 2-1 确认“轻量三层”架构与 JSON 数据格式（`schemaVersion=1`），写入 `docs/阶段2设计说明.md`
- [x] 2-2 领域恢复支持：`Book.restoreBorrowState`、`User.resetBorrowedCount`、`Librarian` 兼容注释
- [x] 2-3 仓储层：`LibraryRepository`、`LibraryData`、`InMemoryLibraryRepository`、`JsonFileLibraryRepository`、`LibraryJsonCodec`
- [x] 2-4 服务层：`LibraryService`（增删查借还、罚款、加载重建计数与一致性校验、保存失败回滚）、`SampleData`
- [x] 2-5 演示与打包：`ui.Stage2Demo`、Gson 2.11.0、maven-shade-plugin、`0.2.0-stage2` 可执行 JAR
- [x] 2-6 测试：新增 31 个（模型恢复 5、编解码 6、文件仓储 8、服务 12），总计 87 个全部通过
- [x] 2-7 验证：`mvn -B clean verify` 成功；新目录首次运行与已有 `data/` 再次运行 JAR 均 exit 0、结果幂等
- [x] 2-8 文档：README、阶段2设计说明、项目开发计划、planning 三文件同步更新
- [x] 2-9 交付：分步提交、推送 `main`、打并推送 `stage2-storage` 标签

## 关键决策

- 仓库初始为空：在 `Library-management-system/` 中从零搭建；`main` 始终可运行，每阶段完成后推送并打标签。
- 包名严格使用指导书要求的顶层包 `model`（不额外加公司前缀）。
- 教师最大借阅量指导书未给出，取 **10**（高于学生的 5）。
- 期刊借阅天数指导书未单列：按角色默认（教师 60 天、学生 30 天）。
- 未指定分类（`category == null`）：按默认规则，教师 60 天 / 学生 30 天，罚款 0.5 元/天。
- 罚款金额用 `BigDecimal` 计算并保留两位小数（`HALF_UP`）。
- `Date` 对外一律防御性拷贝，避免调用方修改内部状态。
- 借阅/归还由 `Book` 同步维护 `User.borrowedCount`，业务层不要重复调用 `borrowItem()/returnItem()`。
- `Librarian` 在阶段 1 内置一个内存目录（`ArrayList<Book>`）承载 `addBook/removeBook`，阶段 2 起迁移到统一存储层。
- **用户明确选择“轻量三层”**：`ui → service → repository`，`model` 贯穿；不引入 Spring/MyBatis/数据库，Gson 2.11.0 做 JSON 编解码并 shade 进单一可执行 JAR。
- 系统馆藏的唯一数据源是 `LibraryService` + `LibraryRepository`；`Librarian.managedBooks` 仅保留为阶段 1 指导书兼容目录（回归测试用），不随管理员对象持久化。
- JSON 不保存用户 `borrowedCount`：service 加载时先 `resetBorrowedCount()`，再按借出图书逐本重建并校验上限、借阅者存在、ID 唯一。
- 文件保存采用“同目录临时文件 → 主文件存在则复制 `.bak` → 原子移动（不支持则普通替换）→ finally 清理临时文件”；主文件损坏/缺失且有有效备份时恢复并修复主文件。
- 所有 service 变更成功后立即 `repository.save`；保存抛 `RuntimeException` 时逆操作回滚内存并重新上抛原异常。
- 阶段 2 不提前加锁/造异常体系：业务级并发留阶段 5，自定义异常留阶段 4，Map/泛型留阶段 3。

## 遇到的错误

| 错误 | 尝试次数 | 解决方案 |
|---|---|---|
| `Format-Hex -Count` 参数不存在（Windows PowerShell 5.1） | 1 | 改用 `[System.IO.File]::ReadAllBytes` 读取文件头 |
| PowerShell 5.1 `ReleaseComObject` 参数报错 / 脚本中文路径乱码 | 1 | 以 `python-docx` 解析已转换的 `实训1_extracted.docx`，不再走 Word COM |
| `git init` 的 stderr 警告在 `$ErrorActionPreference='Stop'` 下被当作终止错误 | 1 | 改用 `$ErrorActionPreference='Continue'` 并检查 `$LASTEXITCODE` |
| 阶段2误用不存在的 Maven 路径 `C:\Users\Administrator\.m2\apache-maven-3.9.9\bin\mvn.cmd`，命令未启动 | 1 | `Get-Command mvn` 无结果后定位到可用 Maven Wrapper：`C:\Users\Oct-2\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd`（或 IntelliJ 自带 `D:\IntelliJ IDEA 2026.1\plugins\maven\lib\maven3\bin\mvn.cmd`）；日志写入 `_work` 后检查 `$LASTEXITCODE` |

## 后续阶段待办（滚动更新）

- 阶段 2 起：每个阶段开始前重新阅读本计划与 `findings.md`，更新状态后再动手。
- 阶段 3（待用户确认开始）：集合优化与泛型应用——`Map` 索引、`Set` 去重、泛型仓储/结果类型、搜索排序统计、续借、借阅历史；改造时保持 JSON schema 兼容或提供迁移，并保留 87 个回归测试全绿。
- 后续阶段：阶段 4 自定义异常与日志；阶段 5 并发锁与并发测试；阶段 6 登录/角色菜单/续借整合、Word 报告、5–8 分钟 MP4、`v1.0.0` 与 ZIP 发布。
