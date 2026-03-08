#!/usr/bin/python
# -*- encoding: utf-8 -*-
import re
import pandas as pd
import pymysql
import random


def handle_num(num):
    if isinstance(num, float):
        if num.is_integer():
            return int(num)
        return round(num, 2)
    elif isinstance(num, int):
        return num
    return num


class MyDB:
    def __init__(self):
        self.conn = pymysql.connect(user="root",
                                    password="123456",
                                    host="master",
                                    port=3306,
                                    db="echarts",
                                    charset="utf8mb4")

    def update(self, sql):
        cursor = None
        try:
            cursor = self.conn.cursor()
            for sql in re.sub("\\s+", " ", sql).split(";"):
                sql = sql.strip()
                if len(sql) == 0: continue
                cursor.execute(sql)
            self.conn.commit()
        finally:
            if cursor is not None: cursor.close()
            cursor = None

    def query_json(self, sql):
        cursor = None
        try:
            cursor = self.conn.cursor()
            cursor.execute(sql)
            result = cursor.fetchall()
            columns = [desc[0] for desc in cursor.description]

            # 处理每行数据中的每个字段
            processed_data = []
            for row in result:
                processed_row = [handle_num(value) for value in row]
                processed_data.append(processed_row)

            df = pd.DataFrame(processed_data, columns=columns)
            return df.to_json(orient='records', force_ascii=False)
        finally:
            if cursor is not None:
                cursor.close()
