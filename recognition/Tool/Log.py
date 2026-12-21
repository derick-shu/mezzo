import logging
import os.path
import datetime

def InitLog():
    global logger
    try:
        logger = logging.getLogger('Log')
        logger.setLevel(logging.DEBUG)
        fh = logging.FileHandler('ilog.log')
        fh.setLevel(logging.DEBUG)
        ch = logging.StreamHandler()
        ch.setLevel(logging.DEBUG)
        formatter = logging.Formatter('%(asctime)s - %(name)s - %(levelname)s - %(message)s')
        fh.setFormatter(formatter)
        ch.setFormatter(formatter)
        logger.addHandler(fh)
        logger.addHandler(ch)
        print('InitLog')
    except:
        print('')
def WriteLog(logmes):
    try:
        if os.path.isfile('ilog.log')==False:
           InitLog()
        logger.info(str(logmes))
    except Exception as e:
        print("WriteLog:"+str(e))


def DeleteFile():
    filepath = os.path.realpath('ilog.log')
    timestamp = os.path.getctime(filepath)
    file_create_time = str(datetime.datetime.fromtimestamp(timestamp)).split(' ')[0]
    current_time = str(datetime.datetime.now()).split(' ')[0]
    if current_time !=file_create_time:
        os.unlink(filepath)
        InitLog()

