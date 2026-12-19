# 任务计划（工作记忆）

## 总体目标

完成《简易图书馆管理系统》面向对象课程设计：按指导书六个实训阶段逐步迭代，每一阶段都做到可编译、可运行、可测试，并**分阶段提交、推送 GitHub、打里程碑标签**；最终按评分表提交：

1. 完整系统源代码（Git 仓库链接 / ZIP）
2. 课程设计报告（WORD，结构完整、图文并茂）
3. 系统演示视频（5–8 分钟，MP4）

## 当前阶段

**实训 1：项目基础框架搭建** —— ✅ 已完成（里程碑 `stage1-framework`）；下一步：阶段 2 数据存储实现

## 阶段清单

- [x] 阶段 0：任务分析、六阶段计划、仓库与工程初始化
- [x] 阶段 1：项目基础框架搭建（model 层：LibraryItem / Book / User 体系 / 接口 / 枚举 / 规则 / 测试 / 演示 / 文档）
- [ ] 阶段 2：数据存储实现（持久化，重启可恢复）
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

## 遇到的错误

| 错误 | 尝试次数 | 解决方案 |
|---|---|---|
| `Format-Hex -Count` 参数不存在（Windows PowerShell 5.1） | 1 | 改用 `[System.IO.File]::ReadAllBytes` 读取文件头 |
| PowerShell 5.1 `ReleaseComObject` 参数报错 / 脚本中文路径乱码 | 1 | 以 `python-docx` 解析已转换的 `实训1_extracted.docx`，不再走 Word COM |
| `git init` 的 stderr 警告在 `$ErrorActionPreference='Stop'` 下被当作终止错误 | 1 | 改用 `$ErrorActionPreference='Continue'` 并检查 `$LASTEXITCODE` |

## 后续阶段待办（滚动更新）

- 阶段 2 起：每个阶段开始前重新阅读本计划与 `findings.md`，更新状态后再动手。
- 阶段 2（待用户确认开始）：数据存储实现——设计图书/用户/借阅记录文件格式与数据访问层，启动加载、变更落盘、重启可恢复；迁移 `Librarian.managedBooks`，处理 `borrower` 引用与 `borrowedCount` 的重建。
