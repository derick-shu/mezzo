"""Tiny logging helper: writes to ilog.log and the console."""
import datetime
import logging
import os.path

logger = None


def InitLog():
    global logger
    logger = logging.getLogger('Log')
    if logger.handlers:  # already set up (InitLog called twice)
        return
    logger.setLevel(logging.DEBUG)
    formatter = logging.Formatter('%(asctime)s - %(name)s - %(levelname)s - %(message)s')
    for handler in (logging.FileHandler('ilog.log'), logging.StreamHandler()):
        handler.setLevel(logging.DEBUG)
        handler.setFormatter(formatter)
        logger.addHandler(handler)


def WriteLog(logmes):
    # Set up on first use, so logging also works under Gunicorn, where __main__ never runs.
    if logger is None:
        InitLog()
    try:
        logger.info(str(logmes))
    except Exception as e:
        print("WriteLog:" + str(e))


def DeleteFile():
    """Delete ilog.log if it was created on an earlier day, then start a new one."""
    filepath = os.path.realpath('ilog.log')
    timestamp = os.path.getctime(filepath)
    file_create_time = str(datetime.datetime.fromtimestamp(timestamp)).split(' ')[0]
    current_time = str(datetime.datetime.now()).split(' ')[0]
    if current_time != file_create_time:
        os.unlink(filepath)
        InitLog()
