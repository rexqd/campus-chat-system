-- 干净的初始结构：不包含任何历史用户、密码、手机号、聊天消息或上传文件。
-- 适用于 MySQL 8.0；已有数据库会由 baseline-on-migrate 跳过本迁移。

CREATE TABLE `user` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(50) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `sex` VARCHAR(20) DEFAULT NULL,
  `age` INT DEFAULT NULL,
  `phone` VARCHAR(50) DEFAULT NULL,
  `role` VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
  `avatar` VARCHAR(500) DEFAULT NULL,
  `status` VARCHAR(20) DEFAULT 'OFFLINE',
  `sound_notify` TINYINT DEFAULT 1,
  `vibrate_notify` TINYINT DEFAULT 1,
  `dnd_mode` TINYINT DEFAULT 0,
  `dnd_start_time` VARCHAR(5) DEFAULT NULL,
  `dnd_end_time` VARCHAR(5) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `notice` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(255) DEFAULT NULL,
  `content` TEXT,
  `time` VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `imsingle` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `content` TEXT,
  `fromuser` VARCHAR(255) DEFAULT NULL,
  `fromavatar` VARCHAR(500) DEFAULT NULL,
  `time` VARCHAR(255) DEFAULT NULL,
  `type` VARCHAR(50) DEFAULT NULL,
  `touser` VARCHAR(255) DEFAULT NULL,
  `toavatar` VARCHAR(500) DEFAULT NULL,
  `readed` INT DEFAULT 0,
  `recalled` INT DEFAULT 0,
  `reply_id` INT DEFAULT NULL,
  `reply_content` TEXT,
  `reply_user` VARCHAR(100) DEFAULT NULL,
  `forwarded` TINYINT DEFAULT 0,
  `forward_from` VARCHAR(100) DEFAULT NULL,
  `forward_msg_id` INT DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `imgroup` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `group_id` INT DEFAULT 1,
  `content` TEXT,
  `name` VARCHAR(255) DEFAULT NULL,
  `avatar` VARCHAR(500) DEFAULT NULL,
  `time` VARCHAR(255) DEFAULT NULL,
  `type` VARCHAR(50) DEFAULT NULL,
  `reply_id` INT DEFAULT NULL,
  `reply_content` TEXT,
  `reply_user` VARCHAR(100) DEFAULT NULL,
  `mentioned_users` TEXT,
  `recalled` INT DEFAULT 0,
  `forwarded` TINYINT DEFAULT 0,
  `forward_from` VARCHAR(100) DEFAULT NULL,
  `forward_msg_id` INT DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `chat_group` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `group_name` VARCHAR(100) NOT NULL,
  `group_avatar` VARCHAR(500) DEFAULT NULL,
  `creator_id` INT NOT NULL,
  `creator_name` VARCHAR(50) NOT NULL,
  `description` VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `group_member` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `group_id` INT NOT NULL,
  `user_id` INT NOT NULL,
  `user_name` VARCHAR(50) NOT NULL,
  `user_role` VARCHAR(20) NOT NULL,
  `join_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `is_admin` TINYINT DEFAULT 0,
  `is_muted` TINYINT DEFAULT 0,
  `muted_by` VARCHAR(50) DEFAULT NULL,
  `muted_time` DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_member` (`group_id`, `user_id`),
  KEY `idx_group_member_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `group_announcement` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `group_id` INT NOT NULL,
  `title` VARCHAR(100) NOT NULL,
  `content` TEXT NOT NULL,
  `creator_id` INT NOT NULL,
  `creator_name` VARCHAR(50) NOT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_top` TINYINT DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_announcement_group` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `group_file` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `group_id` INT NOT NULL,
  `file_name` VARCHAR(255) NOT NULL,
  `file_path` VARCHAR(500) NOT NULL,
  `file_size` BIGINT NOT NULL,
  `file_type` VARCHAR(50) DEFAULT NULL,
  `uploader_id` INT NOT NULL,
  `uploader_name` VARCHAR(50) NOT NULL,
  `upload_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `download_count` INT DEFAULT 0,
  `description` VARCHAR(500) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `group_vote` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `group_id` INT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `description` TEXT,
  `vote_type` TINYINT DEFAULT 0,
  `creator_id` INT NOT NULL,
  `creator_name` VARCHAR(50) NOT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `end_time` DATETIME DEFAULT NULL,
  `status` TINYINT DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_vote_group` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `vote_option` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `vote_id` INT NOT NULL,
  `option_text` VARCHAR(200) NOT NULL,
  `option_order` INT DEFAULT 0,
  `vote_count` INT DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_vote_option_vote` (`vote_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `vote_record` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `vote_id` INT NOT NULL,
  `user_id` INT NOT NULL,
  `user_name` VARCHAR(50) NOT NULL,
  `option_ids` VARCHAR(200) NOT NULL,
  `vote_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_vote_user` (`vote_id`, `user_id`),
  KEY `idx_vote_record_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `group_sign_task` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `group_id` INT NOT NULL,
  `title` VARCHAR(100) NOT NULL,
  `creator_id` INT NOT NULL,
  `creator_name` VARCHAR(50) NOT NULL,
  `start_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `end_time` DATETIME NOT NULL,
  `status` TINYINT DEFAULT 0,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `location_required` TINYINT DEFAULT 0,
  `location_name` VARCHAR(100) DEFAULT NULL,
  `latitude` DECIMAL(10,7) DEFAULT NULL,
  `longitude` DECIMAL(10,7) DEFAULT NULL,
  `radius_meter` INT DEFAULT 100,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `group_sign_record` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `task_id` INT NOT NULL,
  `group_id` INT NOT NULL,
  `user_id` INT NOT NULL,
  `user_name` VARCHAR(50) NOT NULL,
  `sign_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `latitude` DECIMAL(10,7) DEFAULT NULL,
  `longitude` DECIMAL(10,7) DEFAULT NULL,
  `distance_meter` DECIMAL(10,2) DEFAULT NULL,
  `location_valid` TINYINT DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sign_task_user` (`task_id`, `user_id`),
  KEY `idx_sign_record_group` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `chat_group`
  (`id`, `group_name`, `group_avatar`, `creator_id`, `creator_name`, `description`)
VALUES
  (1, '聊天室', '', 0, '系统', '默认聊天室，所有注册用户可见');
