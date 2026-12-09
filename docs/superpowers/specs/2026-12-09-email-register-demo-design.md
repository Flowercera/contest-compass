# 邮箱注册（演示版）与 Agent 读取学生背景 设计

- 日期：2026-12-09
- 状态：已实现（2026-12-09）
- 范围：学生账号体系调整 + 赛事顾问 Agent 读取专业/年级

## 1. 目标

1. 学生账号标识由自定用户名改为**邮箱**，登录使用**邮箱 + 密码**。
2. 注册表单精简为：邮箱、验证码、昵称、密码、确认密码、专业、年级；去掉用户名与学校。
3. 专业、年级作为学生基础信息，注册时**必填**。
4. 赛事顾问 Agent 在推荐赛事且用户未提供专业/年级时，调用工具查询，而不是反复询问用户。
5. 演示版不真实发信：验证码固定 `123456`，页面直接提示；保留发码接口作为将来接入真实邮件的替换点。

## 2. 非目标

- 真实邮件发送、SMTP/第三方 ESP 接入。
- Redis 验证码冷却、IP 限流、每日上限。
- 邮箱找回密码、邮箱二次验证。
- 保留学校字段或旧用户名登录兼容。

## 3. 数据模型与迁移

### 3.1 `portal.student`

- `username VARCHAR(50) NOT NULL UNIQUE` → `email VARCHAR(254) NOT NULL UNIQUE`。
- 删除 `school`。
- `major`、`grade` 列保留；必填由应用层校验（`@NotBlank`），DB 不新增 `NOT NULL`，避免已有数据迁移失败。
- `nickname`、`password`、时间戳不变。

### 3.2 迁移脚本

新增 `server/src/main/resources/sql/migrate_email_login.sql`（幂等，供已初始化库手工执行）：

```sql
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'portal' AND table_name = 'student'
          AND column_name = 'username'
    ) THEN
        ALTER TABLE portal.student RENAME COLUMN username TO email;
    END IF;
END $$;

ALTER TABLE portal.student ALTER COLUMN email TYPE VARCHAR(254);
ALTER TABLE portal.student DROP COLUMN IF EXISTS school;

-- 演示账号邮箱化并补基础信息（项目未上线，假设无其他真实存量）
UPDATE portal.student
SET email = 'student@example.com',
    major = COALESCE(NULLIF(major, ''), '计算机科学与技术'),
    grade = COALESCE(NULLIF(grade, ''), '大二')
WHERE email = 'student';
```

### 3.3 初始化脚本同步

- `init.sql`、`migrate_m3_m4_student.sql`：`student` 表定义改为 `email VARCHAR(254) NOT NULL UNIQUE`，删除 `school`，`major`/`grade` 注释更新为必填。
- `seed.sql`：演示学生改为
  `student@example.com / student123`，并写入 `major`、`grade`；冲突键改为 `email`。

## 4. 后端改动

- `Student` 实体：`username → email`，删除 `school`。
- `StudentRegisterDTO`：字段 `email`（`@Email`）、`code`（验证码）、`nickname`、`password`、`major`（`@NotBlank`）、`grade`（`@NotBlank`）；删除 `username`、`school`。
- 新增 `StudentLoginDTO(email, password)`；**不修改**管理端与学生端共用的 `LoginDTO`。
- 新增 `POST /api/student/email-code`：
  - 入参 `email`；
  - 校验邮箱格式与未被注册（已注册返回业务错误）；
  - 演示模式返回 `{ "mockCode": "123456" }`；
  - 将来接入真实邮件时，此处改为异步发送并返回空。
- `register`：
  - 校验 `code` 等于配置项 `student.register.fixed-code`；
  - 校验邮箱唯一；BCrypt 加密密码；
  - 成功后直接签发学生 JWT（保持现有行为）。
- `login`：按 `email` 查询，密码校验不变。
- JWT claims 与返回体中的 `username → email`（`studentAuth` 的前端展示名回退 `nickname || email`）。
- `application.yml` 新增 `student.register.fixed-code: "123456"`（非密钥）。
- `AuthBoundaryTest`：注册请求体改为新字段；登录请求体改为 `email`。

## 5. Agent 读取学生专业/年级（工具方案）

### 5.1 只读映射

在 `agent-service/app/modules/student/` 新增：

- `models.py`：`Student(PortalBase)`，`__tablename__ = "student"`，`schema = "portal"`，字段 `id`、`email`、`nickname`、`major`、`grade`（只读映射，不参与建表）。
- `repository.py`：`get_profile(user_id)`，使用现有 `PortalSessionFactory` 查询并返回专业/年级。

### 5.2 工具

在 `agent-service/app/agents/tools.py` 新增：

```python
from langchain_core.runnables import RunnableConfig

@tool
async def query_student_profile(config: RunnableConfig):
    """查询当前登录学生的专业和年级。当用户请求推荐赛事、但未在对话中说明专业或年级时调用。"""
    user_id = config.get("configurable", {}).get("user_id")
    ...
```

- `user_id` 由 LangGraph 自动注入的 `RunnableConfig` 取得，不作为模型可见参数。
- 返回 `{"major": ..., "grade": ...}`；查不到时返回空对象。
- 工具加入 [competition_advisor.py](agent-service/app/agents/competition_advisor.py) 的 `tools` 列表。

### 5.3 传递用户上下文

[ChatService.chat_stream](agent-service/app/modules/chat/service.py#L17) 的调用配置增加 `user_id`：

```python
config = {
    "configurable": {
        "thread_id": str(request.thread_id),
        "user_id": user_id,
    }
}
```

`configurable` 仅用于运行时注入，不写入检查点。

### 5.4 系统提示调整

[competition_advisor.py](agent-service/app/agents/competition_advisor.py#L13) 的 `SYSTEM_PROMPT`：

- 明确：用户请求推荐赛事时，若对话中未提供专业或年级，**先调用 `query_student_profile`**，不要直接询问用户。
- 只有工具返回为空时，才追问专业或年级。
- 原"追问所在年级"的示例改为追问意向类别或目标级别。

## 6. 前端改动

- [StudentAuthDialog.vue](client/src/components/common/StudentAuthDialog.vue)：
  - 登录 Tab：字段改为"邮箱"，增加邮箱格式校验。
  - 注册 Tab：邮箱、验证码（右侧"获取验证码"按钮，点击后调 `email-code` 并开始 60 秒倒计时）、昵称、密码、确认密码、专业（必填）、年级（必填）。
  - 邮箱/验证码项下方常驻提示"演示环境验证码：123456"。
  - 删除用户名、学校输入。
- [studentAuth.js](client/src/store/studentAuth.js)：`login`/`register` 参数改为邮箱体系；展示名回退 `nickname || email`。
- [student.js](client/src/api/student.js)：新增 `sendEmailCode(email)`，注册/登录调用参数调整。
- 清理其他 `username` 引用（展示、回退等）。

## 7. 演示模式说明

- 验证码校验链路完整存在，仅发送环节为模拟。
- 从演示切真实邮件时，只需替换 `email-code` 的发送实现，并在需要时补充 Redis 冷却与限流；注册校验逻辑不变。

## 8. 测试点

- 注册：成功；验证码错误被拒；邮箱重复被拒；缺专业或年级被拦；邮箱格式非法被拦。
- 登录：邮箱 + 正确密码成功；错误密码失败；未注册邮箱失败；`student@example.com / student123` 可登录。
- 发码接口：已注册邮箱返回业务错误；未注册邮箱返回 `mockCode`。
- Agent：用户说"推荐适合我的竞赛"且未提专业/年级时，工具被调用并基于专业/年级推荐，不追问这两项；工具无数据时才追问。
- 回归：收藏、站内信、学生 JWT 鉴权不受影响。

## 9. 部署注意

- 已初始化的本地/生产库需手工执行 `migrate_email_login.sql`。
- 演示账号邮箱化后，`seed.sql` 的冲突键须同步为 `email`。
