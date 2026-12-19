# 进度日志

## 2026-12-19 · 阶段 0–1 启动

- 读取 `实训1.doc`：通过 Word COM 转为 `_work/实训1_extracted.docx`，再用 python-docx 完整提取正文与表格（提取结果 3.7K tokens，含 5 张表）。
- 读取评分表图片：确认三项提交物（源代码 Git/ZIP、Word 报告、5–8 分钟 MP4）。
- 探测远程仓库：经本地代理访问 GitHub API，确认仓库为 public、空仓库、默认分支 `main`；凭据可用。
- 探测工具链：JDK 21、IntelliJ 自带 Maven 3.9.11、Maven Central 可达。
- 初始化本地仓库 `Library-management-system/`（`main`，remote origin 已配置，仓库级代理已配置）。
- 输出六阶段开发计划与工作记忆文件。

## 待办 / 下一步

- 编写 `pom.xml` 与 model 层源码；
- 编写 JUnit 5 测试与 `Stage1Demo`；
- 构建、测试、运行演示；
- 分步提交推送并打 `stage1-framework` 标签。

