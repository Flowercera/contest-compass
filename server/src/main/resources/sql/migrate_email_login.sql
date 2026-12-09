-- 学生账号由用户名改为邮箱（演示版）
-- 用法：docker exec -i competition-portal-postgres psql -U postgres -d competition_portal < migrate_email_login.sql
-- 幂等：可重复执行。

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

COMMENT ON COLUMN portal.student.email IS '登录邮箱（唯一）';
COMMENT ON COLUMN portal.student.major IS '专业（必填）';
COMMENT ON COLUMN portal.student.grade IS '年级（必填）';

-- 演示账号邮箱化并补基础信息（项目未上线，假设无其他真实存量）
UPDATE portal.student
SET email = 'student@example.com',
    major = COALESCE(NULLIF(major, ''), '计算机科学与技术'),
    grade = COALESCE(NULLIF(grade, ''), '大二')
WHERE email = 'student';
