-- 执行前请先清理重复用户名；唯一索引是防止并发注册重复账号的最终保障。
ALTER TABLE `user` ADD CONSTRAINT `uk_user_name` UNIQUE (`name`);

CREATE INDEX `idx_imgroup_group_id_id` ON `imgroup` (`group_id`, `id`);
CREATE INDEX `idx_imsingle_conversation` ON `imsingle` (`fromuser`, `touser`, `id`);
CREATE INDEX `idx_imsingle_unread` ON `imsingle` (`touser`, `readed`, `fromuser`);
CREATE INDEX `idx_group_file_group_time` ON `group_file` (`group_id`, `upload_time`);
CREATE INDEX `idx_sign_task_group_status` ON `group_sign_task` (`group_id`, `status`, `end_time`);
