import logging

LogName = 'Umi-OCR_log'
LogFileName = 'Umi-OCR_debug.log'


class Logger:

    def __init__(self):
        self.initLogger()

    def initLogger(self):
        '''Initialize logging'''

        # Logger
        self.logger = logging.getLogger(LogName)
        self.logger.setLevel(logging.DEBUG)

        # Console
        streamHandler = logging.StreamHandler()
        streamHandler.setLevel(logging.DEBUG)
        formatPrint = logging.Formatter(
            '【%(levelname)s】 %(message)s')
        streamHandler.setFormatter(formatPrint)
        # self.logger.addHandler(streamHandler)

        return
        # Log file
        fileHandler = logging.FileHandler(LogFileName)
        fileHandler.setLevel(logging.ERROR)
        formatFile = logging.Formatter(
            '''
【%(levelname)s】 %(asctime)s
%(message)s
    File: %(module)s | Function: %(funcName)s | Line: %(lineno)d
    Thread id: %(thread)d | Thread name: %(thread)s''')
        fileHandler.setFormatter(formatFile)
        self.logger.addHandler(fileHandler)


LOG = Logger()


def GetLog():
    return LOG.logger
