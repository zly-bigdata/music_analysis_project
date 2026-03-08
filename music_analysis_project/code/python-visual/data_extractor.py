#!/usr/bin/python
# -*- encoding: utf-8 -*-
import re

from dbutils import MyDB


class MyData:
    def __init__(self):
        self.pool = []
        for _ in range(4):
            self.pool.append(MyDB())
        self.album_type_counts = None
        self.album_type_views_sorted = None
        self.artist_top_metrics = None
        self.danceability_high_views = None
        self.valence_high_stream = None
        self.valence_low_stream = None
        self.scatter_duration_views = None
        self.scatter_views_likes = None
        self.scatter_views_stream = None
        self.track_top_metrics = None
        self.ed_sheeran_total_listened = None
        self.predict_result = None

    def update(self, sql):
        db = None
        try:
            db = self.pool.pop()
            db.update(sql)
        finally:
            if db is not None:
                self.pool.append(db)

    def query(self, sql):
        db = None
        try:
            db = self.pool.pop()
            return db.query_json(sql)
        finally:
            if db is not None:
                self.pool.append(db)

    def init_user_table(self):
        """
        手动执行建库语句
        CREATE DATABASE IF NOT EXISTS echarts CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
        :return:
        """
        create_sql = """
        DROP TABLE IF EXISTS echarts.t_user;
        CREATE TABLE IF NOT EXISTS echarts.t_user (
            username VARCHAR(16) COMMENT '用户id',
            password VARCHAR(16) COMMENT '密码',
            name VARCHAR(32) COMMENT '姓名',
            gender VARCHAR(8) COMMENT '性别,female,male',
            age VARCHAR(4) COMMENT '年龄',
            phone VARCHAR(16) COMMENT '手机号码',
            PRIMARY KEY (username)
        ) ENGINE = InnoDB,
        DEFAULT CHARSET = utf8mb4,
        COLLATE = utf8mb4_unicode_ci,
        COMMENT = '用户表';
        """
        self.update(create_sql)
        self.add_user("admin", "admin")

    def add_user(self, username, password):
        sql = f"INSERT INTO t_user (username, password,name,gender,age,phone) VALUES ('{username}', '{password}','韩梅梅','female','18','11012345678')"
        self.update(sql)

    def get_user(self, username, password):
        password = re.sub("\\s+", "", password)
        # 修改个人信息的查看
        if password == "":
            sql = f"SELECT * FROM t_user WHERE username = '{username}'"
        else:
            # 登录验证查看
            sql = f"SELECT * FROM t_user WHERE username = '{username}' AND password = '{password}'"
        return self.query(sql)

    # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # #
    # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # #
    # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # #
    # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # #
    # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # # #

    def get_data(self, target):
        option = None
        if target == 'album_type_counts':
            option = self.get_album_type_counts()
        elif target == 'album_type_views_sorted':
            option = self.get_album_type_views_sorted()
        elif target == 'artist_top_metrics':
            option = self.get_artist_top_metrics()
        elif target == 'danceability_high_views':
            option = self.get_danceability_high_views()
        elif target == 'valence_high_stream':
            option = self.get_valence_high_stream()
        elif target == 'valence_low_stream':
            option = self.get_valence_low_stream()
        elif target == 'scatter_duration_views':
            option = self.get_scatter_duration_views()
        elif target == 'scatter_views_likes':
            option = self.get_scatter_views_likes()
        elif target == 'scatter_views_stream':
            option = self.get_scatter_views_stream()
        elif target == 'track_top_metrics':
            option = self.get_track_top_metrics()
        elif target == 'ed_sheeran_total_listened':
            option = self.get_ed_sheeran_total_listened()
        elif target == 'predict_result':
            option = self.get_predict_result()
        return option

    def get_album_type_counts(self):
        if self.album_type_counts is None:
            self.album_type_counts = self.query("SELECT album_type, cnt FROM album_type_counts")
        return self.album_type_counts

    def get_album_type_views_sorted(self):
        if self.album_type_views_sorted is None:
            self.album_type_views_sorted = self.query("SELECT album_type, views_billions FROM album_type_views_sorted ORDER BY views_billions DESC")
        return self.album_type_views_sorted

    def get_artist_top_metrics(self):
        if self.artist_top_metrics is None:
            self.artist_top_metrics = self.query("SELECT artist, total_listened_billions, youtube_views_billions, spotify_stream_billions FROM artist_top_metrics")
        return self.artist_top_metrics

    def get_danceability_high_views(self):
        if self.danceability_high_views is None:
            self.danceability_high_views = self.query("SELECT track, danceability, views_billions FROM danceability_high_views ORDER BY views_billions DESC")
        return self.danceability_high_views

    def get_valence_high_stream(self):
        if self.valence_high_stream is None:
            self.valence_high_stream = self.query("SELECT track, valence, stream_billions FROM valence_high_stream ORDER BY stream_billions DESC")
        return self.valence_high_stream

    def get_valence_low_stream(self):
        if self.valence_low_stream is None:
            self.valence_low_stream = self.query("SELECT track, valence, stream_billions FROM valence_low_stream ORDER BY stream_billions DESC")
        return self.valence_low_stream

    def get_scatter_duration_views(self):
        if self.scatter_duration_views is None:
            self.scatter_duration_views = self.query("SELECT album_type, duration_minutes, views FROM scatter_duration_views")
        return self.scatter_duration_views

    def get_scatter_views_likes(self):
        if self.scatter_views_likes is None:
            self.scatter_views_likes = self.query("SELECT album_type, views_billions, likes_millions FROM scatter_views_likes")
        return self.scatter_views_likes

    def get_scatter_views_stream(self):
        if self.scatter_views_stream is None:
            self.scatter_views_stream = self.query("SELECT album_type, views_billions, stream_billions FROM scatter_views_stream")
        return self.scatter_views_stream

    def get_track_top_metrics(self):
        if self.track_top_metrics is None:
            self.track_top_metrics = self.query("SELECT track, views_billions, likes_millions, stream_billions FROM track_top_metrics")
        return self.track_top_metrics

    def get_ed_sheeran_total_listened(self):
        if self.ed_sheeran_total_listened is None:
            self.ed_sheeran_total_listened = self.query("SELECT track, total_listened_billions FROM ed_sheeran_total_listened ORDER BY total_listened_billions DESC")
        return self.ed_sheeran_total_listened

    def get_predict_result(self):
        if self.predict_result is None:
            self.predict_result = self.query("SELECT `Track` as track, label, prediction FROM predict_result ORDER BY `Track`")
        return self.predict_result

if __name__ == '__main__':
    data = MyData()
    data.init_user_table()
    print('记得先创建用户表')
