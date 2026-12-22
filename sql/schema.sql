-- ============================================================
-- 码上作业（CodeHive）计算机学科在线作业系统 - 数据库结构
-- MySQL 8.0+ / utf8mb4
-- ============================================================
CREATE DATABASE IF NOT EXISTS online_homework DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE online_homework;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS grade_log;
DROP TABLE IF EXISTS appeal;
DROP TABLE IF EXISTS submission_answer;
DROP TABLE IF EXISTS submission;
DROP TABLE IF EXISTS assignment_question;
DROP TABLE IF EXISTS assignment;
DROP TABLE IF EXISTS question;
DROP TABLE IF EXISTS knowledge_point;
DROP TABLE IF EXISTS teach_class_student;
DROP TABLE IF EXISTS teach_class_clazz;
DROP TABLE IF EXISTS teach_class;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS clazz;
DROP TABLE IF EXISTS major;

-- 1. 专业
CREATE TABLE major (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '专业ID',
  code VARCHAR(20) NOT NULL UNIQUE COMMENT '专业代码',
  name VARCHAR(50) NOT NULL COMMENT '专业名称',
  college VARCHAR(50) NOT NULL COMMENT '所属学院',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_major_name (name)
) ENGINE=InnoDB COMMENT='专业表';

-- 2. 班级
CREATE TABLE clazz (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '班级ID',
  code VARCHAR(30) NOT NULL UNIQUE COMMENT '班级编号',
  name VARCHAR(50) NOT NULL COMMENT '班级名称',
  grade INT NOT NULL COMMENT '入学年级',
  major_id BIGINT NOT NULL COMMENT '所属专业ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_clazz_major (major_id)
) ENGINE=InnoDB COMMENT='班级表';

-- 3. 用户（管理员 / 教师 / 助教 / 学生）
CREATE TABLE sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(40) NOT NULL UNIQUE COMMENT '登录名',
  password VARCHAR(120) NOT NULL COMMENT 'PBKDF2 密码哈希',
  real_name VARCHAR(30) NOT NULL COMMENT '真实姓名',
  role VARCHAR(20) NOT NULL COMMENT 'ADMIN/TEACHER/ASSISTANT/STUDENT',
  student_no VARCHAR(30) DEFAULT NULL COMMENT '学号（学生）',
  staff_no VARCHAR(30) DEFAULT NULL COMMENT '工号（教职工）',
  gender TINYINT NOT NULL DEFAULT 1 COMMENT '1男 2女',
  email VARCHAR(60) DEFAULT NULL,
  phone VARCHAR(20) DEFAULT NULL,
  major_id BIGINT DEFAULT NULL COMMENT '专业（学生）',
  class_id BIGINT DEFAULT NULL COMMENT '班级（学生）',
  title VARCHAR(30) DEFAULT NULL COMMENT '职称',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_user_role (role),
  KEY idx_user_class (class_id),
  KEY idx_user_major (major_id),
  UNIQUE KEY uk_user_student_no (student_no)
) ENGINE=InnoDB COMMENT='用户表';

-- 4. 课程
CREATE TABLE course (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '课程ID',
  code VARCHAR(30) NOT NULL UNIQUE COMMENT '课程编号',
  name VARCHAR(60) NOT NULL COMMENT '课程名称',
  credit DECIMAL(3,1) NOT NULL DEFAULT 3.0 COMMENT '学分',
  category VARCHAR(20) NOT NULL DEFAULT '专业必修' COMMENT '课程性质',
  description VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='课程表';

-- 5. 教学班（某学期由某教师开设的某门课程）
CREATE TABLE teach_class (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '教学班ID',
  code VARCHAR(30) NOT NULL UNIQUE COMMENT '教学班编号',
  name VARCHAR(80) NOT NULL COMMENT '教学班名称',
  course_id BIGINT NOT NULL COMMENT '课程ID',
  semester VARCHAR(20) NOT NULL COMMENT '学期，如 2026-2027-1',
  teacher_id BIGINT NOT NULL COMMENT '授课教师ID',
  assistant_id BIGINT DEFAULT NULL COMMENT '助教ID',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0停用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_tc_course (course_id),
  KEY idx_tc_teacher (teacher_id),
  KEY idx_tc_assistant (assistant_id),
  KEY idx_tc_semester (semester)
) ENGINE=InnoDB COMMENT='教学班表';

-- 6. 教学班-行政班 关联
CREATE TABLE teach_class_clazz (
  teach_class_id BIGINT NOT NULL,
  clazz_id BIGINT NOT NULL,
  PRIMARY KEY (teach_class_id, clazz_id)
) ENGINE=InnoDB COMMENT='教学班包含的行政班';

-- 7. 教学班-学生 名单
CREATE TABLE teach_class_student (
  teach_class_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  PRIMARY KEY (teach_class_id, student_id),
  KEY idx_tcs_student (student_id)
) ENGINE=InnoDB COMMENT='教学班学生名单';

-- 8. 知识点
CREATE TABLE knowledge_point (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '知识点ID',
  course_id BIGINT NOT NULL COMMENT '所属课程',
  name VARCHAR(60) NOT NULL COMMENT '知识点名称',
  description VARCHAR(200) DEFAULT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  KEY idx_kp_course (course_id)
) ENGINE=InnoDB COMMENT='知识点表';

-- 9. 题库
CREATE TABLE question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '题目ID',
  course_id BIGINT NOT NULL COMMENT '所属课程',
  knowledge_point_id BIGINT DEFAULT NULL COMMENT '知识点ID',
  type VARCHAR(20) NOT NULL COMMENT 'SINGLE/MULTIPLE/JUDGE/SHORT/CODE',
  difficulty TINYINT NOT NULL DEFAULT 2 COMMENT '1易 2中 3难',
  stem TEXT NOT NULL COMMENT '题干',
  options_json TEXT DEFAULT NULL COMMENT '选项JSON，如 [{"key":"A","text":"..."}]',
  answer TEXT DEFAULT NULL COMMENT '标准答案：客观题为选项字母/T/F，主观题为评分要点',
  analysis TEXT DEFAULT NULL COMMENT '解析',
  default_score DECIMAL(5,1) NOT NULL DEFAULT 5.0 COMMENT '默认分值',
  language VARCHAR(20) DEFAULT NULL COMMENT '编程题语言',
  created_by BIGINT DEFAULT NULL COMMENT '创建人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_question_course (course_id),
  KEY idx_question_kp (knowledge_point_id),
  KEY idx_question_type (type)
) ENGINE=InnoDB COMMENT='题库表';

-- 10. 作业
CREATE TABLE assignment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '作业ID',
  teach_class_id BIGINT NOT NULL COMMENT '所属教学班',
  title VARCHAR(100) NOT NULL COMMENT '作业标题',
  description TEXT DEFAULT NULL COMMENT '作业说明',
  start_time DATETIME NOT NULL COMMENT '开始时间',
  deadline DATETIME NOT NULL COMMENT '截止时间',
  allow_late TINYINT NOT NULL DEFAULT 0 COMMENT '是否允许迟交',
  late_penalty INT NOT NULL DEFAULT 0 COMMENT '迟交扣分百分比',
  total_score DECIMAL(6,1) NOT NULL DEFAULT 100.0 COMMENT '作业满分',
  shuffle_questions TINYINT NOT NULL DEFAULT 0 COMMENT '是否乱序出题',
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/CLOSED',
  created_by BIGINT NOT NULL COMMENT '发布人',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  published_at DATETIME DEFAULT NULL COMMENT '发布时间',
  KEY idx_assignment_tc (teach_class_id),
  KEY idx_assignment_status (status)
) ENGINE=InnoDB COMMENT='作业表';

-- 11. 作业题目（题库快照，保证历史作业不受题库修改影响）
CREATE TABLE assignment_question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '作业题目ID',
  assignment_id BIGINT NOT NULL COMMENT '作业ID',
  question_id BIGINT NOT NULL COMMENT '来源题库题目ID',
  type VARCHAR(20) NOT NULL COMMENT '题型快照',
  knowledge_point_id BIGINT DEFAULT NULL COMMENT '知识点ID快照',
  knowledge_point_name VARCHAR(60) DEFAULT NULL COMMENT '知识点名称快照',
  difficulty TINYINT DEFAULT NULL COMMENT '难度快照',
  stem TEXT NOT NULL COMMENT '题干快照',
  options_json TEXT DEFAULT NULL COMMENT '选项快照',
  answer TEXT DEFAULT NULL COMMENT '答案快照',
  analysis TEXT DEFAULT NULL COMMENT '解析快照',
  language VARCHAR(20) DEFAULT NULL COMMENT '编程语言快照',
  score DECIMAL(5,1) NOT NULL COMMENT '本题分值',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '题目顺序',
  KEY idx_aq_assignment (assignment_id),
  KEY idx_aq_kp (knowledge_point_name)
) ENGINE=InnoDB COMMENT='作业题目快照表';

-- 12. 提交记录
CREATE TABLE submission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '提交ID',
  assignment_id BIGINT NOT NULL COMMENT '作业ID',
  student_id BIGINT NOT NULL COMMENT '学生ID',
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/SUBMITTED/GRADED',
  objective_score DECIMAL(6,1) NOT NULL DEFAULT 0.0 COMMENT '客观题得分',
  subjective_score DECIMAL(6,1) NOT NULL DEFAULT 0.0 COMMENT '主观题得分',
  raw_score DECIMAL(6,1) NOT NULL DEFAULT 0.0 COMMENT '扣分前原始分',
  total_score DECIMAL(6,1) NOT NULL DEFAULT 0.0 COMMENT '最终得分（含迟交扣分）',
  is_late TINYINT NOT NULL DEFAULT 0 COMMENT '是否迟交',
  submitted_at DATETIME DEFAULT NULL COMMENT '提交时间',
  graded_by BIGINT DEFAULT NULL COMMENT '批改人',
  graded_at DATETIME DEFAULT NULL COMMENT '批改完成时间',
  teacher_comment VARCHAR(500) DEFAULT NULL COMMENT '总评语',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_sub_assignment_student (assignment_id, student_id),
  KEY idx_sub_student (student_id),
  KEY idx_sub_status (status)
) ENGINE=InnoDB COMMENT='作业提交表';

-- 13. 作答明细
CREATE TABLE submission_answer (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '作答明细ID',
  submission_id BIGINT NOT NULL COMMENT '提交ID',
  assignment_question_id BIGINT NOT NULL COMMENT '作业题目ID',
  answer_text TEXT DEFAULT NULL COMMENT '学生作答内容',
  is_correct TINYINT DEFAULT NULL COMMENT '客观题是否正确（1/0）',
  score DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '本题得分',
  graded TINYINT NOT NULL DEFAULT 0 COMMENT '是否已评分',
  comment VARCHAR(300) DEFAULT NULL COMMENT '本题评语',
  UNIQUE KEY uk_answer_sub_q (submission_id, assignment_question_id),
  KEY idx_answer_aq (assignment_question_id)
) ENGINE=InnoDB COMMENT='作答明细表';

-- 14. 成绩变更日志（审计留痕）
CREATE TABLE grade_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  submission_id BIGINT NOT NULL,
  operator_id BIGINT DEFAULT NULL,
  operator_name VARCHAR(30) DEFAULT NULL,
  change_type VARCHAR(20) NOT NULL COMMENT 'AUTO/MANUAL/REGRADE/APPEAL',
  old_score DECIMAL(6,1) DEFAULT NULL,
  new_score DECIMAL(6,1) DEFAULT NULL,
  reason VARCHAR(300) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_log_submission (submission_id)
) ENGINE=InnoDB COMMENT='成绩变更日志表';

-- 15. 成绩复核申诉
CREATE TABLE appeal (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  submission_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  question_id BIGINT NOT NULL COMMENT '申诉的作业题目ID（主观题）',
  reason VARCHAR(500) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ACCEPTED/REJECTED',
  reply VARCHAR(500) DEFAULT NULL,
  adjust_score DECIMAL(5,1) DEFAULT NULL COMMENT '复核后该题得分',
  handled_by BIGINT DEFAULT NULL,
  handled_at DATETIME DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_appeal_sub (submission_id),
  KEY idx_appeal_student (student_id),
  KEY idx_appeal_status (status)
) ENGINE=InnoDB COMMENT='成绩复核申诉表';

-- 16. 站内通知
CREATE TABLE notification (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  content VARCHAR(500) DEFAULT NULL,
  type VARCHAR(20) NOT NULL DEFAULT 'SYSTEM' COMMENT 'ASSIGNMENT/GRADE/APPEAL/APPEAL_RESULT/SYSTEM',
  is_read TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_notify_user (user_id, is_read)
) ENGINE=InnoDB COMMENT='站内通知表';

SET FOREIGN_KEY_CHECKS = 1;