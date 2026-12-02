# CFAMS

PC/App账号共用sys_user，但登录会话按服务端`clientType=PC/APP`隔离。PC登录需`campus:pc:login`，App需`campus:app:login`及有效校园绑定；人员类型不自动授权。原会话需要重新登录。执行`CFAMS/sql/09_双端准入与角色.sql`及`10_App普通业务权限.sql`后，在用户管理分配“App普通用户”“App维修执行人员”或“PC资产管理员”角色；脚本不自动修改已有用户角色。App普通业务和任务执行权限分别控制页面与接口，当前超级管理员保留PC入口。

基于微信小程序的校园固定资产管理系统。

## 仓库结构

- `CFAMS/`：Spring Boot 后端，使用 JDK 21。
- `CFAMS-web/`：Vue 3 管理端。
- `CFAMS-app/`：UniApp + Vue 3 移动端，包含微信小程序及 H5 构建入口。

已完成若依基础框架裁剪、33张数据库表初始化、PC页面与真实业务接口对接。移动端包含校园身份绑定、资产查询扫码、借还申请、报修、维修任务、盘点任务和个人消息，使用同一后端和业务表。基于若依开发，保留各子目录的许可证及原作者说明。构建通过与真实微信、OSS、业务联调是不同验收项，详见本轮开发交付记录。

后端父工程的 Maven 坐标为 `com.cfams:cfams`，Java 基础包统一为 `com.cfams`：

```text
CFAMS/
├── cfams-admin/       统一启动入口及系统管理接口
├── cfams-common/      公共模型与工具
├── cfams-framework/   认证、权限及基础配置
├── cfams-system/      若依系统用户、角色、配置等基础服务
├── cfams-pc/          PC管理端业务
└── cfams-app/         微信小程序业务
```

`cfams-admin` 的启动类为 `com.cfams.CfamsApplication`，同时依赖并加载两个业务模块；`cfams-pc`、`cfams-app` 是同一后端中的业务JAR，不是两个独立启动服务。

业务模块采用“先按业务分包，再在业务包内分层”的目录结构，以资产业务为例：

```text
cfams-pc/src/main/java/com/cfams/
└── asset/
    ├── controller/
    ├── domain/
    │   ├── dto/
    │   └── vo/
    ├── mapper/
    └── service/
        └── impl/
```

移动端沿用业务分包和明确端侧类名。PC业务Service、Mapper、DTO/VO及SQL位于`cfams-pc`；App在`cfams-app`内独立处理自己的业务和数据访问。两端不相互依赖，也不向`cfams-system`抽取校园业务公共方法。两端仍操作同一套业务表，按相同状态约定完成各自流程。

当前保留以下实际业务包；没有实现的占位包和空目录已清理：

| 模块 | 功能包 |
| --- | --- |
| cfams-pc | identity、message、asset、qrcode、borrow、repair、inventory、scrap、statistics、attachment、campus |
| cfams-app | 校园认证、个人资料、资产扫码、借还申请、报修与维修执行、盘点执行、消息及附件入口 |

类别、场所维护归入PC资产包，用户、角色、菜单等继续沿用原有若依系统模块。App类使用明确的App前缀，避免与PC的全限定类名、Spring Bean名称及MyBatis命名空间冲突。

PC接口包括人员/绑定、类别场所、台账/导入导出、二维码、借还审核交接、维修派工核验、盘点、两级报废、消息、附件和统计。原有17个表实体继续位于 `cfams-common/src/main/java/com/cfams/common/entity`，本轮不新增跨端公共业务层。PC和App各自维护Service、Mapper及读写模型；消息、附件授权、提醒和业务状态检查也分别处理。端侧DTO限制可写字段，App本人身份、具体任务归属及状态由服务端核验。

业务代码采用普通JavaBean、明确类型、传统switch及显式类型转换，不使用record、var、switch表达式或instanceof模式变量。实体、DTO、VO属性访问方法统一由Lombok `@Getter`、`@Setter`生成；显式业务方法与构造器有中文用途说明。JDK 21运行配置不变。DTO/VO按“业务＋用途＋DTO/VO”命名，例如`AssetQueryDTO`、`AssetSaveDTO`、`BorrowAuditDTO`、`RepairAssignDTO`、`AssetImportResultVO`。

简单固定的单表SQL使用Mapper注解，动态筛选、多表关联、批量操作及复杂统计保留XML；同一方法只定义一份SQL。普通列表保持只读查询；办理借还、维修、盘点等状态变更时，在同一事务中锁定相关资产及单据，配合预期状态条件更新，防止双端并发写入绕过业务校验。履历和通知随事务提交。PC接口实时检查账号和权限，数据范围沿用角色配置；App入口另核验有效校园绑定、本人单据及实际任务分配。统计响应区分当前分类/存量与事件时间趋势。

## 本地运行

1. 使用 MySQL 8 创建空库 cfams，按01至12顺序执行CFAMS/sql中初始化脚本；已有数据库仅执行尚未应用的迁移，不重复执行01至03。12将终端登录与人员业务分离：学生借还报修、教职工另可盘点、维修人员执行维修；角色菜单仅决定小程序登录资格，PC业务菜单权限继续生效。原始ry_20260417.sql仅为来源参考。
2. 核对 `cfams-admin/src/main/resources/application.yml` 与 `application-druid.yml` 中的MySQL、Redis、上传目录及Token配置；本机使用具体配置，发布前检查真实凭据。
3. 将 `JAVA_HOME` 指向JDK 21，在后端目录执行 `mvn clean package`，再执行 `java -jar cfams-admin/target/cfams-admin.jar`，端口8081。
4. 前端目录执行 `npm install`、`npm run dev`，访问 http://127.0.0.1:5173；生产构建 `npm run build:prod`。
5. 若依初始化演示账号为admin，演示密码admin123，部署到公开环境前修改。
6. OSS配置放在application.yml根节点`alioss`，字段为`endpoint`、`access-key-id`、`access-key-secret`、`bucket-name`，Endpoint须与桶地域一致。也兼容`campus.oss.*`与`CFAMS_OSS_*`环境变量。附件私有，授权后签名地址有效期300秒；不要提交真实密钥。
7. 移动端在`CFAMS-app`执行`npm ci`、`npm run dev:h5`，开发端口5174；构建使用`npm run build:h5`和`npm run build:mp-weixin`。微信开发者工具导入`dist/build/mp-weixin`，真机服务地址通过`VITE_DEVICE_API_BASE_URL`配置。
8. 微信登录需配置前端`src/manifest.json`中的`mp-weixin.appid`及服务端`CFAMS_WECHAT_APPID`、`CFAMS_WECHAT_SECRET`（或`campus.wechat.appid/secret`）。首次校园绑定使用PC名册发放的一次性凭据。H5用于页面开发与调试，不冒充小程序微信授权。完整运行说明和35个App接口文档位于`C:\Users\Lenovo\OneDrive\Desktop\毕设\App开发交付`。

## 分支约定

- `dev`：唯一的日常开发分支，统一跟踪和提交后端、PC前端及后续小程序代码。
- `master`：保留可运行的稳定版本，功能验证通过后从 `dev` 合并。

前后端共用仓库根目录的一个 `.git`，所有代码都在同一个 `dev` 分支中维护，不再使用 `dev-server`、`dev-web`、`dev-app`。

本机统一工作目录为 `E:\毕业设计\CFAMS-repository`。后续修改该目录下的项目，不从旧的独立项目目录向此仓库推送。

日常在仓库根目录执行：

```bash
git switch dev
git pull --ff-only
# 修改代码并完成相关编译、测试后：
git status
git add .
git diff --cached --stat
git commit -m "feat: 实现资产分类管理"
git push
```

本地 `dev` 跟踪 `origin/dev`。提交前检查暂存文件，真实连接凭据、构建输出和本地环境配置不提交。前后端可以在同一次提交中完成配套修改。

阶段功能验证通过后创建 `dev → master` 的 Pull Request。合并后继续在 `dev` 开发；需要同步稳定分支上的新提交时，先保存当前修改，再执行 `git fetch origin`、`git merge origin/master`、`git push`。不对共享分支强制推送。
