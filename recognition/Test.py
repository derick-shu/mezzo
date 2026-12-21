import base64
import urllib.request
import json,socket
import time,cv2
import hashlib


headers = {'Content-Type': 'application/json'}

def RunImage(image):
    jsonobj={}
    _, img_encode = cv2.imencode('.jpg', image)
    data = img_encode.tobytes()
    jsonobj["page"] = 1
    jsonobj["Image"] = base64.b64encode(data).decode()
    jsondata = json.dumps(jsonobj)
    data = bytes(jsondata, 'utf8')
    request = urllib.request.Request(url="http://127.0.0.1:6000/RunImage", headers=headers, data=data)
    response = urllib.request.urlopen(request, timeout=10)
    readtext = str(response.read()).replace("b", '').replace("'", '')
    print(readtext)
    

def RunFile():
    jsonobj={}
    jsonobj["page"] = 1
    jsonobj["FileName"] = "./AudioLabs/Audio/P3/1.jpg"
    jsondata = json.dumps(jsonobj)
    data = bytes(jsondata, 'utf8')
    request = urllib.request.Request(url="http://127.0.0.1:6000/RunFile", headers=headers, data=data)
    response = urllib.request.urlopen(request, timeout=10)
    readtext = str(response.read()).replace("b", '').replace("'", '')
    print(readtext)
    
    
if __name__ == '__main__':
    import sys
    img=cv2.imread(sys.argv[1] if len(sys.argv) > 1 else "sample.jpg")  # pass an image path
    print(img.shape)
    RunImage(img)
    #RunFile()

