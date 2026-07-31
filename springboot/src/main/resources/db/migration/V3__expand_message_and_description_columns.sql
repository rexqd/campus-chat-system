-- 历史结构中的消息和文件描述字段过短，可能导致 AI 长回复或描述被截断。
ALTER TABLE `imsingle` MODIFY COLUMN `content` TEXT NULL;
ALTER TABLE `imgroup` MODIFY COLUMN `content` TEXT NULL;
ALTER TABLE `group_file` MODIFY COLUMN `description` VARCHAR(500) NULL;
