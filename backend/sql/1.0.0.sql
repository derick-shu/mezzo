use ai_music_beat;

drop table if exists app_user;
create table app_user
(
  id          bigint auto_increment not null comment 'primary key',
  device_code varchar(255)          not null comment 'device code',
  nickname    varchar(255)          not null comment 'nickname',
  create_time datetime              not null comment 'create time',
  primary key (id)
) comment 'mobile user';

drop table if exists user_music;
create table user_music
(
  id               bigint auto_increment not null comment 'primary key',
  user_id          bigint                not null comment 'user primary key',
  name             varchar(500)          not null comment 'name',
  status           tinyint               not null comment 'status',
  access_type           tinyint unsigned   not null comment 'access type',
  page_path        json                  not null comment 'score path',
  parsed_page_path json                  null comment 'parsed score path',
  source_id        bigint                null comment 'source primary key',
  source_modified  bit(1) default b'0'   not null comment 'modified source',
  create_time      datetime              not null comment 'create time',
  update_time      datetime              null comment 'update time',
  primary key (id)
) comment 'user score';

drop table if exists user_music_beat;
create table user_music_beat
(
  id           bigint auto_increment not null comment 'primary key',
  music_id     bigint                not null comment 'score primary key',
  page         int                   not null comment 'page',
  sort         int                   not null comment 'sort',
  bpm          int                   not null comment 'beats per minute',
  beat         int                   not null comment 'beat',
  note         int                   not null comment 'note',
  loops        int                   not null comment 'loop count',
  beat_accents json                  not null comment 'beat accents',
  create_time  datetime              not null comment 'create time',
  update_time  datetime              null comment 'update time',
  primary key (id)
) comment 'user score beat';

drop table if exists user_collection;
create table user_collection
(
  user_id     bigint   not null comment 'user primary key',
  music_id    bigint   not null comment 'score primary key',
  create_time datetime not null comment 'create time',
  update_time datetime null comment 'update time',
  primary key (user_id, music_id)
) comment 'user favorite';