ALTER TABLE `t_conference_member` ADD COLUMN `_room_type` tinyint NOT NULL DEFAULT 1;
ALTER TABLE `t_conference_member_event` ADD COLUMN `_room_type` tinyint NOT NULL DEFAULT 1;
