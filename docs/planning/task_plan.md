# 任务计划：阶段 6 · 实训6（系统整合、界面优化与项目报告）

> 更新：2026-12-27 16:50（Asia/Shanghai）
> 当前阶段：**阶段 6 代码、测试、报告与答辩 FAQ 已完成并推送 `main`（`5390d47`）；演示视频按用户要求暂停，待确认后再继续；`stage6-final`/`v1.0.0` 标签待视频确认与最终定版后创建**
> 依据：《实训6.doc》+ 课程设计报告模板
> 版本：`0.6.0-stage6`
> 测试基线：阶段 1–5 **155 个** → 阶段 6 **188 个**（净增 33）
> 最终构建：`mvn -B clean verify` BUILD SUCCESS；JAR **64,967 字节**（`_work/stage6-fix-verify.log`）

## 当前状态速览

| 项 | 状态 |
| --- | --- |
| 指导书/模板核对 | ✅ 完成（正文/表格提取，模板 5 章 11 表格，报告结构已确认） |
| 系统日志 `SystemLogger` | ✅ 完成 + 5 测试；日志路径不可写只提示 stderr，不改变业务结果 |
| 图书搜索 | ✅ 完成 + 菜单入口 + 测试；空关键词提示后留在搜索中重输，0 取消 |
| 图书修改 | ✅ 完成 + 管理员菜单 + 测试；任一步 0 取消且不保存，无效分类提示重试 |
| 借阅历史 `BorrowRecord` | ✅ 完成 + 菜单查询 + 测试；归还只更新状态，快照不随改名变化 |
| 业务/管理/界面整合 | ✅ 完成（BookManager/UserManager/LibraryService/Menu/LibrarySystem/pom） |
| 集成自测修复 | ✅ 学生/教师菜单补 `1. 浏览全部图书`；日志职责归位（Menu 不直接写日志；入口记启动/退出，Service 记删除当前账户 WARN） |
| 全量测试与真实演示 | ✅ **188 tests** 全绿；四组真实 JAR 演示（guest/admin/invalid/ui）exit 0、stderr 0 字节；并发对比入口重跑 3 次结果稳定 |
| README / 阶段 6 设计说明 / 项目开发计划 | ✅ 已更新到 188 测试、64,967 字节与最终行为口径 |
| planning 三文件 | ✅ 本文件已重写；`findings.md`、`progress.md` 已追加阶段 6 最终记录 |
| 课程设计报告 DOCX + PDF | ✅ 已生成并核验：**22 页、12 张表、11 幅图**（封面图 1 幅）；含真实截图、逐项对照源码的类图/流程图、关键代码、测试表、心得与交付状态说明 |
| 答辩常见问题 | ✅ `docs/答辩常见问题.md`（29 问，含设计思路、改进方向、188 测试口径与视频暂停状态） |
| 演示视频 | ⏸ **按用户要求暂停**：`_work/video` 仅有分镜、截图渲染、讲解稿、草稿配音等中间素材；尚未合成最终 MP4，不列入已交付物 |
| 最终提交/推送/标签 | ✅ 本地提交 `f85b798`、`5390d47` 已完成；✅ 2026-12-27 17:29 左右已推送 `main` 到 `origin`（`aeea32c..5390d47`），`git ls-remote` 核验远端 `main`=`5390d47e05dcaec0b4284a97029bf251092e82bb`，工作树干净；⏳ `stage6-final`、`v1.0.0` 标签暂缓到视频确认与最终交付后创建 |

## 阶段 6 任务清单

| 编号 | 任务 | 状态 |
| --- | --- | --- |
| 6-1 | 提取《实训6.doc》与报告模板，明确任务 1/2/3 与验收 | ✅ |
| 6-2 | `util.SystemLogger`：默认/可配置路径、UTF-8 追加、格式、CR/LF 脱敏、失败降级 | ✅ |
| 6-3 | `model.BorrowRecord`：快照、防御副本、归还一次、状态文本 | ✅ |
| 6-4 | `BookManager`：搜索、修改、借阅历史、借还/维护日志 | ✅ |
| 6-5 | `UserManager`：增删改日志 | ✅ |
| 6-6 | `LibraryService`：登出、搜索、修改、历史、登录/借还日志、删除当前账户 WARN、异常契约保持 | ✅ |
| 6-7 | `Menu`：访客搜索、学生/教师浏览+搜索+历史、管理员修改/搜索/全部历史；中文提示、输入校验；不直接写日志 | ✅ |
| 6-8 | `LibrarySystem`：标题“实训6”、入口记录启动/退出日志；`pom.xml` 0.6.0-stage6、surefire 测试日志隔离 | ✅ |
| 6-9 | 测试：`SystemLoggerTest` 5、`BorrowRecordTest` 4、`BookManagerStage6Test` 7、`UserManagerStage6Test` 2、`LibraryServiceStage6Test` 4、`MenuStage6Test` 10；`LibrarySystemTest` 3 | ✅ |
| 6-10 | `mvn -B clean verify` 188 通过；JAR 64,967 字节；四组真实演示 + 日志核验 + 并发对比 3 次 | ✅ |
| 6-11 | README、阶段 6 设计说明、项目开发计划、planning 三文件 | ✅ |
| 6-12 | 报告素材：类协作图/流程图/异常图、真实运行截图 | ✅ |
| 6-13 | `docs/课程设计报告.docx`、`docs/课程设计报告.pdf`（22 页） | ✅ |
| 6-14 | 5 分钟系统演示 MP4 | ⏸ 用户要求先暂停，等待确认 |
| 6-15 | `docs/答辩常见问题.md` | ✅ |
| 6-16 | 最终审查、`git diff --check`、测试复验、提交、推送 `main`、标签与远端核验 | ✅ 本地检查/提交与推送 `main`、远端核验已完成（`5390d47`）；⏳ 最终标签待视频确认与定版 |

## 已完成的关键设计决策

1. **严格按《实训6.doc》**：不实现密码、续借、罚款缴纳、持久化；总体设想未列入当阶段指导书的，作为后续改进项如实说明。
2. **日志在业务层与入口**：`LibraryService` 记录登录/登出与删除当前账户被拒的 WARN，`BookManager`/`UserManager` 记录借还、图书/用户增删改，`LibrarySystem.start()` 进入主菜单前记启动、返回后记退出；`Menu` 不直接写日志，空编号登录委托 `libraryService.login` 记 WARN。
3. **日志格式**：`yyyy-MM-dd HH:mm:ss.SSS | INFO/WARN/ERROR | 动作 | 消息`；默认 `logs/library.log`，`-Dlibrary.log.file=...` 覆盖；surefire 指到 `target/test-logs/library.log`；新测试 `@TempDir` 隔离。
4. **搜索**：`BookManager.searchBooks(String)` 按编号/书名/作者/ISBN/分类中文名包含匹配、忽略大小写，服务层空/空白返回空列表；菜单提示“编号/书名/作者/ISBN/分类，0 取消”，空关键词提示后留在循环重输，0 取消，无结果提示未找到。
5. **修改**：`BookManager.updateBook(bookId,title,author,isbn,category)`；空书名返回 false 不改字段；作者/ISBN null→空串；分类 null 保留原值；不改编号/借阅状态；业务层被调用时写 `BOOK_UPDATE`。界面回车保留原值，任一步 0 取消且不保存，无效分类提示重试。
6. **借阅历史**：`BorrowRecord` 为借阅时书名/姓名快照；借出成功追加；归还成功后倒序找同书最近未归还记录 `markReturned`；`getBorrowHistory()` 倒序新列表；管理员看全部、学生/教师只看本人；重启清空（无持久化）。
7. **权限与异常契约保持**：登录仍按用户编号无密码；`login` 捕获 `UserNotFoundException` 返回 null 并记 WARN；`borrowBook` 资格/上限异常仍抛出；`returnBook` 仅本人；删除仍有借阅用户返回 false 并记 WARN；删除当前登录管理员由业务层拒绝并记 WARN，界面只提示。
8. **无新增运行期依赖**：仅 JDK + JUnit 5（test）；日志用 `java.nio.file`；报告用 python-docx + office-kit 渲染；视频草稿在 `_work/video`，不属于提交范围。
9. **用户最新指示优先**：用户要求演示视频暂停、先完成其余内容；因此不合成/不交付 MP4，不创建最终视频标签，文档如实写明视频待确认。

## 已完成验证

- `mvn -B clean verify`：**188 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**（`_work/stage6-final-verify.log`，Finished 2026-12-27T16:55:14+08:00）；阶段 1–5 基线 155 全部回归；JAR `target/library-0.6.0-stage6.jar` **64,967 字节**，SHA-256 `740C7AAF701615A42D11E57D99F558486606A2A5DAA979E9D8724E58C80129B0`。
- 真实演示（最终 JAR，独立 JVM，`-Dlibrary.log.file` 隔离）：`stage6-guest`（exit 0，stderr 0 B，日志 21 行）、`stage6-admin`（0，0，26 行）、`stage6-invalid`（0，0，18 行）、`stage6-ui`（0，0，22 行）；每组仅一条 `SYSTEM` 启动与一条退出日志。
- 并发对比入口 `thread.ThreadSafetyComparison` 在最终 JAR 上连续运行 3 次：均 exit 0、stderr 0 字节；每次不安全组 3 人成功、安全组 1 人成功。
- 报告：DOCX 126 段落、12 表、11 内嵌图；PDF **22 页**、1,735,389 字节，无模板提示/占位；最终值 188、64,967 出现在正文，旧值 181、64,765 已清除。
- 文档：README、阶段 6 设计说明、项目开发计划、答辩 FAQ、报告、规划记录统一为最终实测值与视频暂停状态。
- Git：`f85b798`（代码与测试）、`5390d47`（报告、FAQ 与交付记录）已推送 `origin/main`（`aeea32c..5390d47`）；`git -c http.sslBackend=openssl ls-remote origin refs/heads/main` 返回 `5390d47e05dcaec0b4284a97029bf251092e82bb`，与本地 `HEAD` 一致，工作树干净；`stage6-final`/`v1.0.0` 标签暂缓到视频确认后创建。
- 已修复的过程问题：旧标题断言、测试夹具违反领域规则（B001 改参考书后让学生借、管理员姓名写“李老师”）；最终集成自测补齐学生/教师浏览入口、空关键词重输、修改任一步取消/无效分类重试，并把空编号登录、删除当前账户与退出日志归位，新增 7 个测试（含日志不可写仍可借还）。

## 下一步（等用户确认后）

1. 用户确认后再继续演示视频：`_work/video` 中已有分镜 `storyboard.json`、幻灯片渲染脚本、真实输出截图与草稿配音；草稿配音为神经网络中文语音，最终时长与内容需以合成后的 MP4 实测为准（草稿计划约 5 分 42 秒，非已交付视频）。
2. 合成后校验 MP4 时长、编码、音轨与字幕可读性，再决定是否提交到 `docs/演示视频/`。
3. `main` 已推送并核验（`5390d47`）；最终定版后创建并推送 `stage6-final`、`v1.0.0` 标签，`git ls-remote` 核验并补入 progress。
4. 最终中文总结：交付物路径、188 测试结果、报告/FAQ 状态、视频暂停待确认、真实边界（无密码/续借/持久化）与推送状态。
