CREATE TABLE `t_conference_member` (
  `_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `_room_id` varchar(64) NOT NULL,
  `_user_id` varchar(64) NOT NULL,
  `_client_id` varchar(64) NOT NULL DEFAULT '',
  `_session_id` bigint(20) NOT NULL DEFAULT 0,
  `_handle_id` bigint(20) NOT NULL DEFAULT 0,
  `_screensharing_handle_id` bigint(20) NOT NULL DEFAULT 0,
  `_server_id` varchar(64) NOT NULL DEFAULT '',
  `_advance` tinyint NOT NULL DEFAULT 0,
  `_robot` tinyint NOT NULL DEFAULT 0,
  `_publishing` tinyint NOT NULL DEFAULT 0,
  `_audio_muted` tinyint NOT NULL DEFAULT 0,
  `_video_muted` tinyint NOT NULL DEFAULT 0,
  `_screensharing` tinyint NOT NULL DEFAULT 0,
  `_online` tinyint NOT NULL DEFAULT 0,
  `_join_count` int(11) NOT NULL DEFAULT 0,
  `_first_join_dt` bigint(20) NOT NULL DEFAULT 0,
  `_last_join_dt` bigint(20) NOT NULL DEFAULT 0,
  `_leave_dt` bigint(20) NOT NULL DEFAULT 0,
  `_leave_reason` tinyint NOT NULL DEFAULT 0,
  `_duration` bigint(20) NOT NULL DEFAULT 0,
  `_extra` text,
  `_create_dt` bigint(20) NOT NULL DEFAULT 0,
  `_update_dt` bigint(20) NOT NULL DEFAULT 0,
  PRIMARY KEY (`_id`)
);

CREATE UNIQUE INDEX `uk_conf_member` ON `t_conference_member` (`_room_id`,`_user_id`,`_client_id`);
CREATE INDEX `idx_conf_member_room_online` ON `t_conference_member` (`_room_id`,`_online`);
CREATE INDEX `idx_conf_member_user` ON `t_conference_member` (`_user_id`,`_update_dt`);

CREATE TABLE `t_conference_member_event` (
  `_id` bigint(20) NOT NULL AUTO_INCREMENT,
  `_room_id` varchar(64) NOT NULL,
  `_user_id` varchar(64) NOT NULL,
  `_client_id` varchar(64) NOT NULL DEFAULT '',
  `_session_id` bigint(20) NOT NULL DEFAULT 0,
  `_handle_id` bigint(20) NOT NULL DEFAULT 0,
  `_event_type` tinyint NOT NULL,
  `_old_value` varchar(512) NOT NULL DEFAULT '',
  `_new_value` varchar(512) NOT NULL DEFAULT '',
  `_operator` varchar(64) NOT NULL DEFAULT '',
  `_source` tinyint NOT NULL DEFAULT 0,
  `_data` text,
  `_dt` bigint(20) NOT NULL,
  PRIMARY KEY (`_id`)
);

CREATE INDEX `idx_conf_member_event_room_dt` ON `t_conference_member_event` (`_room_id`,`_dt`);
CREATE INDEX `idx_conf_member_event_user_dt` ON `t_conference_member_event` (`_room_id`,`_user_id`,`_dt`);
CREATE INDEX `idx_conf_member_event_type_dt` ON `t_conference_member_event` (`_event_type`,`_dt`);
CREATE INDEX `idx_conf_member_event_user` ON `t_conference_member_event` (`_user_id`,`_dt`);
