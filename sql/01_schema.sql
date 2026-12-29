-- ============================================================
-- 计算机学科在线作业系统 · 建表脚本
-- 数据库：MySQL 8.0  字符集：utf8mb4  排序规则：utf8mb4_0900_ai_ci
-- 说明：不含物理外键，关联关系由应用层校验；所有关联列建普通索引
-- 执行：mysql -u root -p --default-character-set=utf8mb4 < 01_schema.sql
-- ============================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS online_homework
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE online_homework;

-- 可重复执行：按依赖逆序清理旧表
DROP TABLE IF EXISTS submission_file;
DROP TABLE IF EXISTS submission;
DROP TABLE IF EXISTS homework;
DROP TABLE IF EXISTS teaching_class_student;
DROP TABLE IF EXISTS teaching_class;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS admin_class;
DROP TABLE IF EXISTS major;
DROP TABLE IF EXISTS college;

-- 1. 学院表
CREATE TABLE college (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  college_code  VARCHAR(20)  NOT NULL COMMENT '学院代码',
  college_name  VARCHAR(50)  NOT NULL COMMENT '学院名称',
  dean          VARCHAR(50)  DEFAULT NULL COMMENT '院长',
  sort_order    INT          NOT NULL DEFAULT 0 COMMENT '排序',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_college_code (college_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学院表';

-- 2. 专业表
CREATE TABLE major (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  college_id   BIGINT      NOT NULL COMMENT '所属学院',
  major_code   VARCHAR(20) NOT NULL COMMENT '专业代码',
  major_name   VARCHAR(50) NOT NULL COMMENT '专业名称',
  degree       VARCHAR(20) DEFAULT '工学学士' COMMENT '授予学位',
  duration     TINYINT     NOT NULL DEFAULT 4 COMMENT '学制(年)',
  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_major_code (major_code),
  KEY idx_major_college (college_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专业表';

-- 3. 行政班表
CREATE TABLE admin_class (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  major_id     BIGINT      NOT NULL COMMENT '所属专业',
  class_name   VARCHAR(50) NOT NULL COMMENT '班级名称',
  grade        SMALLINT    NOT NULL COMMENT '年级(入学年份)',
  counselor    VARCHAR(50) DEFAULT NULL COMMENT '辅导员',
  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_class_major (major_id),
  KEY idx_class_grade (grade)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行政班表';

-- 4. 用户表
CREATE TABLE sys_user (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username        VARCHAR(50)  NOT NULL COMMENT '登录账号(学号/工号)',
  password        VARCHAR(100) NOT NULL COMMENT 'BCrypt密码',
  real_name       VARCHAR(50)  NOT NULL COMMENT '姓名',
  role            VARCHAR(20)  NOT NULL COMMENT 'ADMIN/TEACHER/STUDENT',
  gender          TINYINT      NOT NULL DEFAULT 0 COMMENT '0未知 1男 2女',
  phone           VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  email           VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  avatar          VARCHAR(255) DEFAULT NULL COMMENT '头像',
  college_id      BIGINT       DEFAULT NULL COMMENT '所属学院',
  major_id        BIGINT       DEFAULT NULL COMMENT '所属专业',
  class_id        BIGINT       DEFAULT NULL COMMENT '行政班',
  title           VARCHAR(30)  DEFAULT NULL COMMENT '教师职称',
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  last_login_time DATETIME     DEFAULT NULL COMMENT '最近登录时间',
  create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_user_role (role),
  KEY idx_user_college (college_id),
  KEY idx_user_major (major_id),
  KEY idx_user_class (class_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 5. 课程表
CREATE TABLE course (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  course_code  VARCHAR(20)  NOT NULL COMMENT '课程代码',
  course_name  VARCHAR(80)  NOT NULL COMMENT '课程名称',
  credit       DECIMAL(3,1) NOT NULL COMMENT '学分',
  total_hours  SMALLINT     NOT NULL DEFAULT 48 COMMENT '总学时',
  course_type  TINYINT      NOT NULL DEFAULT 1 COMMENT '1必修 2选修',
  college_id   BIGINT       NOT NULL COMMENT '开课学院',
  description  VARCHAR(500) DEFAULT NULL COMMENT '课程简介',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_code (course_code),
  KEY idx_course_college (college_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程表';

-- 6. 教学班表
CREATE TABLE teaching_class (
  id                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  class_code           VARCHAR(30)  NOT NULL COMMENT '教学班编号',
  teaching_class_name  VARCHAR(100) NOT NULL COMMENT '教学班名称',
  course_id            BIGINT       NOT NULL COMMENT '课程',
  teacher_id           BIGINT       NOT NULL COMMENT '授课教师',
  semester             VARCHAR(20)  NOT NULL COMMENT '学期',
  capacity             SMALLINT     NOT NULL DEFAULT 60 COMMENT '容量',
  status               TINYINT      NOT NULL DEFAULT 1 COMMENT '0未开课 1进行中 2已结课',
  remark               VARCHAR(255) DEFAULT NULL COMMENT '备注',
  create_time          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_tc_code (class_code),
  KEY idx_tc_course (course_id),
  KEY idx_tc_teacher (teacher_id),
  KEY idx_tc_semester (semester)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学班表';

-- 7. 教学班学生表（选课）
CREATE TABLE teaching_class_student (
  id                 BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  teaching_class_id  BIGINT   NOT NULL COMMENT '教学班',
  student_id         BIGINT   NOT NULL COMMENT '学生',
  select_time        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '选课时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_tc_student (teaching_class_id, student_id),
  KEY idx_tcs_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学班学生(选课)表';

-- 8. 作业表
CREATE TABLE homework (
  id                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  teaching_class_id   BIGINT       NOT NULL COMMENT '教学班',
  title               VARCHAR(100) NOT NULL COMMENT '作业标题',
  content             TEXT         NOT NULL COMMENT '作业要求',
  total_score         DECIMAL(5,1) NOT NULL DEFAULT 100.0 COMMENT '总分',
  publish_time        DATETIME     DEFAULT NULL COMMENT '发布时间',
  deadline            DATETIME     NOT NULL COMMENT '截止时间',
  allow_late          TINYINT      NOT NULL DEFAULT 0 COMMENT '1允许迟交 0禁止',
  status              TINYINT      NOT NULL DEFAULT 0 COMMENT '0草稿 1已发布',
  attachment_name     VARCHAR(255) DEFAULT NULL COMMENT '附件原名',
  attachment_url      VARCHAR(255) DEFAULT NULL COMMENT '附件地址',
  create_by           BIGINT       NOT NULL COMMENT '创建教师',
  create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_hw_class (teaching_class_id),
  KEY idx_hw_status (status),
  KEY idx_hw_deadline (deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作业表';

-- 9. 提交表
CREATE TABLE submission (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  homework_id   BIGINT       NOT NULL COMMENT '作业',
  student_id    BIGINT       NOT NULL COMMENT '学生',
  content       TEXT         DEFAULT NULL COMMENT '文字作答',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1已提交 2已批改 3已退回',
  submit_time   DATETIME     NOT NULL COMMENT '提交时间',
  is_late       TINYINT      NOT NULL DEFAULT 0 COMMENT '1迟交 0正常',
  score         DECIMAL(5,1) DEFAULT NULL COMMENT '得分',
  comment       VARCHAR(500) DEFAULT NULL COMMENT '评语/退回原因',
  graded_by     BIGINT       DEFAULT NULL COMMENT '批改教师',
  graded_time   DATETIME     DEFAULT NULL COMMENT '批改时间',
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次提交时间',
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sub_hw_student (homework_id, student_id),
  KEY idx_sub_student (student_id),
  KEY idx_sub_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作业提交表';

-- 10. 提交附件表
CREATE TABLE submission_file (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  submission_id  BIGINT       NOT NULL COMMENT '提交记录',
  file_name      VARCHAR(255) NOT NULL COMMENT '原文件名',
  file_url       VARCHAR(255) NOT NULL COMMENT '存储路径',
  file_size      BIGINT       NOT NULL DEFAULT 0 COMMENT '字节数',
  file_type      VARCHAR(50)  DEFAULT NULL COMMENT '文件类型',
  create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_sf_submission (submission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='提交附件表';