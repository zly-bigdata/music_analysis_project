CREATE DATABASE IF NOT EXISTS echarts CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
use echarts;


-- 1. 各专辑类型的样本数量统计表
DROP TABLE IF EXISTS album_type_counts;
CREATE TABLE IF NOT EXISTS album_type_counts (
    album_type VARCHAR(64) COMMENT '专辑类型,如album/single/compilation',
    cnt BIGINT COMMENT '该类型记录数(条数)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '各专辑类型的样本数量统计';


-- 2. 各专辑类型的观看量统计表（已排序）
DROP TABLE IF EXISTS album_type_views_sorted;
CREATE TABLE IF NOT EXISTS album_type_views_sorted (
    album_type VARCHAR(64) COMMENT '专辑类型,如album/single/compilation',
    views_billions DOUBLE COMMENT '该类型的Youtube观看量(十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '各专辑类型的观看量统计(已按观看量排序的输出)';


-- 3. 艺人维度三项TOP统计表（综合收听、观看、播放）
DROP TABLE IF EXISTS artist_top_metrics;
CREATE TABLE IF NOT EXISTS artist_top_metrics (
    artist VARCHAR(128) COMMENT '艺人名称',
    total_listened_billions DOUBLE COMMENT '综合收听量(views+stream,十亿)',
    youtube_views_billions DOUBLE COMMENT 'Youtube观看量(十亿)',
    spotify_stream_billions DOUBLE COMMENT 'Spotify播放量(十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '艺人维度的三项TOP统计(综合收听、观看、播放)';


-- 4. 高可舞性歌曲的观看量TOP统计表
DROP TABLE IF EXISTS danceability_high_views;
CREATE TABLE IF NOT EXISTS danceability_high_views (
    track VARCHAR(256) COMMENT '歌曲名',
    danceability DOUBLE COMMENT '可舞性,0~1,三位小数',
    views_billions DOUBLE COMMENT 'Youtube观看量(十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '高可舞性歌曲的观看量TOP统计';


-- 5. 高愉悦度歌曲的播放量TOP统计表
DROP TABLE IF EXISTS valence_high_stream;
CREATE TABLE IF NOT EXISTS valence_high_stream (
    track VARCHAR(256) COMMENT '歌曲名',
    valence DOUBLE COMMENT '愉悦度,0~1,三位小数',
    stream_billions DOUBLE COMMENT 'Spotify播放量(十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '高愉悦度歌曲的播放量TOP统计';


-- 6. 低愉悦度歌曲的播放量TOP统计表
DROP TABLE IF EXISTS valence_low_stream;
CREATE TABLE IF NOT EXISTS valence_low_stream (
    track VARCHAR(256) COMMENT '歌曲名',
    valence DOUBLE COMMENT '愉悦度,0~1,三位小数',
    stream_billions DOUBLE COMMENT 'Spotify播放量(十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '低愉悦度歌曲的播放量TOP统计';


-- 7. 按专辑类型的时长-观看量散点数据表
DROP TABLE IF EXISTS scatter_duration_views;
CREATE TABLE IF NOT EXISTS scatter_duration_views (
    album_type VARCHAR(32) COMMENT '专辑类型,如album/single/compilation',
    duration_minutes DOUBLE COMMENT '歌曲时长(分钟,一位小数)',
    views BIGINT COMMENT 'Youtube观看量(原始数值)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '按专辑类型的时长-观看量散点数据';


-- 8. 按专辑类型的观看量-点赞数散点数据表
DROP TABLE IF EXISTS scatter_views_likes;
CREATE TABLE IF NOT EXISTS scatter_views_likes (
    album_type VARCHAR(32) COMMENT '专辑类型,如album/single/compilation',
    views_billions DOUBLE COMMENT 'Youtube观看量(十亿)',
    likes_millions DOUBLE COMMENT '点赞数(百万)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '按专辑类型的观看量-点赞数散点数据';


-- 9. 按专辑类型的观看量-播放量散点数据表
DROP TABLE IF EXISTS scatter_views_stream;
CREATE TABLE IF NOT EXISTS scatter_views_stream (
    album_type VARCHAR(32) COMMENT '专辑类型,如album/single/compilation',
    views_billions DOUBLE COMMENT 'Youtube观看量(十亿)',
    stream_billions DOUBLE COMMENT 'Spotify播放量(十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '按专辑类型的观看量-播放量散点数据';


-- 10. 歌曲维度三项TOP统计表（观看、点赞、播放）
DROP TABLE IF EXISTS track_top_metrics;
CREATE TABLE IF NOT EXISTS track_top_metrics (
    track VARCHAR(256) COMMENT '歌曲名',
    views_billions DOUBLE COMMENT 'Youtube观看量(十亿)',
    likes_millions DOUBLE COMMENT '点赞数(百万)',
    stream_billions DOUBLE COMMENT 'Spotify播放量(十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = '歌曲维度的三项TOP统计(观看、点赞、播放)';


-- 11. Ed Sheeran歌曲的综合收听量TOP统计表
DROP TABLE IF EXISTS ed_sheeran_total_listened;
CREATE TABLE IF NOT EXISTS ed_sheeran_total_listened (
    track VARCHAR(256) COMMENT 'Ed Sheeran歌曲名',
    total_listened_billions DOUBLE COMMENT '综合收听量(views+stream,十亿)'
) ENGINE = InnoDB,
DEFAULT CHARSET = utf8mb4,
COLLATE = utf8mb4_unicode_ci,
COMMENT = 'Ed Sheeran歌曲的综合收听量TOP统计';