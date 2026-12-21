# -*- coding: utf-8 -*-
#!/usr/bin/env python

import os
import configparser

config = configparser.ConfigParser()
config.readfp(open(os.path.realpath('config.ini')))


def WriteConfig(Section,key,value):
    s=GetAllSection()
    if Section not in str(s):
        config.add_section(Section)
        print(Section)
    config.set(Section, key, value)
    config.write(open(os.path.realpath('config.ini'), 'w'),space_around_delimiters=False)

def ReadConfig(Section,key):
    try:
        value=str(config.get(Section, key))
        if value==None:
           value=""
        return value.replace(" ", "").replace("\n", "").replace("\r", "")
    except:
        print("ReadConfigERR:"+Section)
        return ""
def RemoveNpsSection(section):
    try:
        config.remove_section(section)
        config.write(open(os.path.realpath('config.ini'), 'w'),space_around_delimiters=False)
        print("Remove:"+section)
    except:
        print(section + ' Remove Section err')

def GetAllSection():
    try:
        sections = config.sections()
        return sections
    except:
        print('GetSection err')

if __name__ == '__main__':
    print(GetAllSection())