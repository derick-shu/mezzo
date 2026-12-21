"""Gunicorn entry point for the score recognition Flask service."""

import MainServer

MainServer.Log.InitLog()
MainServer.JT = MainServer.ImgProcess()
MainServer.server.config["JSON_AS_ASCII"] = False
app = MainServer.server
