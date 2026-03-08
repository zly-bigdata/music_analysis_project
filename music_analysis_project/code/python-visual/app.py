#!/usr/bin/python
# -*- encoding: utf-8 -*-
from data_extractor import MyData
import sys

from flask_cors import CORS
from flask import Flask, request, jsonify, render_template, session

# 创建应用对象
app = Flask(__name__)
app.config['SECRET_KEY'] = 'secret!'
# 跨域
CORS(app)


@app.route("/")
def index():
    return render_template("login.html")


# 添加 dashboard 路由
@app.route("/dashboard")
def dashboard():
    username = session.get('username', None)
    if username is None: return render_template("login.html")
    return render_template("dashboard.html")


# 登录路由
@app.route("/login", methods=["POST"])
def login():
    data = request.get_json()
    username = data.get("username")
    password = data.get("password")
    # 这里可以添加数据库查询逻辑，例如：
    result = mydata.get_user(username, password)
    if result:
        session["username"] = username
        return jsonify({"message": "登录成功"})
    else:
        return jsonify({"message": "用户名或密码错误"}), 401


# 登出路由
@app.route("/logout", methods=["POST"])
def logout():
    session.pop('username', None)  # 清空会话中的用户名
    return jsonify({"message": "登出成功"})


@app.route("/get_page_option", methods=["POST"])
def get_page_option():
    data = request.get_json()
    target = data.get("target")
    return mydata.get_data(target)


if __name__ == "__main__":
    mydata = MyData()
    if len(sys.argv) <= 1:
        app.run(debug=True, host="127.0.0.1", port=5173)
    elif sys.argv[1] == "pro":
        app.run(debug=True, host="master", port=5173)
