-- 学生账号由用户名改为邮箱（演示版）
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < migrate_email_login.sql
-- 前置检查：确认旧库除演示账号 'student' 外没有其他需要保留的真实账号
--   SELECT id, username FROM portal.student WHERE username <> 'student';
-- 生产/已初始化库必须手工执行；重命名列与删除 school 不可逆。
-- 幂等：可重复执行。

BEGIN;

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

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'student_username_key'
          AND conrelid = 'portal.student'::regclass
    ) THEN
        ALTER TABLE portal.student RENAME CONSTRAINT student_username_key TO student_email_key;
    END IF;
END $$;

COMMENT ON COLUMN portal.student.email IS '登录邮箱（唯一）';
COMMENT ON COLUMN portal.student.major IS '专业（注册必填，应用层校验）';
COMMENT ON COLUMN portal.student.grade IS '年级（注册必填，应用层校验）';

-- 演示账号邮箱化并补基础信息（项目未上线，假设无其他真实存量）
-- 仅当目标邮箱不存在时更新，避免唯一约束冲突造成半迁移
UPDATE portal.student
SET email = 'student@example.com',
    major = COALESCE(NULLIF(major, ''), '计算机科学与技术'),
    grade = COALESCE(NULLIF(grade, ''), '大二')
WHERE email = 'student'
  AND NOT EXISTS (SELECT 1 FROM portal.student WHERE email = 'student@example.com');

COMMIT;
