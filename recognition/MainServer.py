import time
import cv2,os
from Tool import Log,CvTool
import numpy as np
import flask,threading
from flask import request
import json, time, re
import base64
from DetTool import YoloCvnn
from onnxocr import OcrDet

server = flask.Flask(__name__)

class ImgProcess(object):
    def __init__(self):
        Log.WriteLog("ImgProcess")
        self.JTDet=YoloCvnn.YoloCvnnDet("./model/SegDet.onnx",imgsize=960)
        self.DxpDet = YoloCvnn.YoloCvnnDet("./model/DxpDet.onnx", imgsize=960)
        self.JPDet = YoloCvnn.YoloCvnnDet("./model/JP.onnx",imgsize=320)
        self.OCR = OcrDet.OcrDets(det_model="", rec_model="")
        self.JPDet.T=0.5
        self.DxpDet.T = 0.5
        self.imgname=""
        self.cname={0:'3-4',1: '9-8',2: '4-4',3: '12-8',4: '6-8',5: '3-2',6: '3-8',7: '2-2',8: '6-4',9: '8-8'}
        self.sudo=['prestissimo','vivacissimo','allegrissimo','presto','vivace','allegro','allegretto','moderato','andantino',
                   'andante','adagietto','adagio','grave','larghetto','lento','largo','larghissimo','lmarcia']
        self.oldsudo=""
        self.IsDxp=False

    def Imgool(self,image):
        h, w,_= image.shape
        s=2048/w
        new_size = (2048, int(h*s))
        r_img = cv2.resize(image, new_size, interpolation=cv2.INTER_AREA)

        ning = np.zeros((r_img.shape[0]+ 200, r_img.shape[1]+ 200, 3), dtype="uint8")
        py = int((ning.shape[0] - r_img.shape[0]) / 2)
        px = int((ning.shape[1] - r_img.shape[1]) / 2)
        ning[py:py + r_img.shape[0], px:px + r_img.shape[1]] = r_img
        img, t = CvTool.GetRectImage(ning, 0, 0)
        return img

    def RunOcr(self,image):
        h, w, _ = image.shape
        img=image[0:0 + int(h/2), 0:0 + w]
        result = self.OCR.RunTool(img)
        for res in result[0]:
            text = str(res[1][0]).lower().replace(" ", "")
            tempo = next((item for item in self.sudo if item in text), "")
            bpm_match = re.search(r"(?:=|\|)(\d{2,3})\b", text)
            bpm = int(bpm_match.group(1)) if bpm_match else None
            if bpm is not None and not 10 <= bpm <= 300:
                bpm = None
            if tempo or bpm is not None:
                return tempo, bpm
        return "", None

    def RunJP(self,Img,RectList):
        Result = {}
        DarwL = []
        try:
            for k,v in RectList.items():
                JPL={}
                m=0
                for rect in v:
                    m+=1
                    x1, y1, x2, y2 = rect
                    x=x1
                    y=y1
                    w=x2-x1
                    h=y2-y1
                    rimg = Img[y:y + h, x:x + w]
                    rimg = cv2.cvtColor(rimg, cv2.COLOR_GRAY2BGR)
                    Res=self.JPDet.RunTool(rimg)
                    DarwL.append([x, y, Res])
                    if len(Res)>0:
                        x1, y1, x2, y2, id, s = Res[0]
                        cn = self.cname[int(id)]
                        JPL[m]=cn
                    else:
                        JPL[m]=""
                Result[k]=JPL
            return Result,DarwL
        except Exception as ex:
            e1 = 'error file:{}'.format(ex.__traceback__.tb_frame.f_globals["__file__"])
            e2 = 'error line:{}'.format(ex.__traceback__.tb_lineno)
            Log.WriteLog("RunJP:" + str(e1) + "," + str(e2) + "," + str(ex))
        return Result,DarwL

    def RunTool(self,image):
        # Tempo belongs to one image request; do not leak a previous upload's value.
        self.oldsudo=""
        text,bpm=self.RunOcr(image)
        if text!="":
            self.oldsudo=text
        img = self.Imgool(image)
        bimg = cv2.cvtColor(img, cv2.COLOR_GRAY2BGR)
        if self.IsDxp:
            Res=self.DxpDet.RunTool(bimg)
        else:
            Res=self.JTDet.RunTool(bimg)
        RectList=self.SortParagraph(Res)
        JpRes,DarwL=self.RunJP(img,RectList)
        detimg=self.Darw(bimg,Res,DarwL,self.oldsudo)
        #self.ShowImg(detimg)
        Result={"velocity":self.oldsudo,"bpm":bpm,"beat":JpRes}
        Log.WriteLog("Result="+str(Result))
        return Result,detimg

    def ShowImg(self,image):
        h, w,_= image.shape
        s=640/w
        new_size = (640, int(h*s))
        r_img = cv2.resize(image, new_size, interpolation=cv2.INTER_AREA)
        cv2.imshow("1", r_img)
        cv2.waitKey(0)

    def SaveImg(self,Img,RectList):
        try:
            for k,v in RectList.items():
                i=0
                for rect in v:
                    x1, y1, x2, y2 = rect
                    x=x1
                    y=y1
                    w=x2-x1
                    h=y2-y1
                    rimg = Img[y:y + h, x:x + w]
                    i+=1
                    imgn=self.imgname+"-"+str(k)+"-"+str(i)+'.jpg'
                    print(imgn)
                    cv2.imwrite(imgn,rimg)
                    break
        except:
            print("SaveImg Err")

    def Darw(self,img,result,JPR,T):
        self.PutText(img, T, 10, 50)
        for r in result:
            x1, y1, x2, y2, id, score = r[::]
            if id==0:
                cv2.rectangle(img, (int(x1), int(y1)), (int(x2), int(y2)), (0, 255, 0), 2)
        for jp in JPR:
            x,y,res=jp
            for r in res:
                x1, y1, x2, y2, id, s=r
                cv2.rectangle(img, (int(x1+x), int(y1+y)), (int(x2+x), int(y2+y)), (255, 255, 0), 2)
                cn=self.cname[int(id)]
                self.PutText(img,cn,int(x1+x), int(y1+y))
        return img

    def PutText(self,img,s,x1, y1):
        fontFace = cv2.FONT_HERSHEY_SIMPLEX
        fontScale = 1
        color = (155, 155, 0)
        thickness = 1
        cv2.putText(img, str(s), (x1, y1), fontFace, fontScale, color, thickness, cv2.LINE_AA)

    def SortParagraph(self,result):
        pointlist=[]
        for r in result:
            x1, y1, x2, y2, id, score = r[::]
            if id == 0:
                pointlist.append([x1, y1, x2, y2])
        pl = sorted(pointlist, key=lambda point: point[1])
        plist={}
        vlist=[]
        oy=0
        if len(pl)==0:
            return plist
        lastp=pl[len(pl)-1]
        for p in pl:
            x1, y1, x2, y2=p
            if oy==0:
                vlist.append([x1, y1, x2, y2])
            else:
               if y1-oy>20:
                   vl = sorted(vlist, key=lambda point: point[0])
                   plist[len(plist)+1]=vl
                   vlist=[]
                   vlist.append([x1, y1, x2, y2])
               else:
                   vlist.append([x1, y1, x2, y2])
            if lastp==p:
                vl = sorted(vlist, key=lambda point: point[0])
                plist[len(plist) + 1] = vl
            oy=y1
        return plist

@server.route('/SetModel', methods=['post'])
def SetModel():
    if (request.method == 'POST'):
        try:
            dxp = request.json.get('Model')
            if str(dxp).strip().lower() in {"1", "dual-staff score", "dual", "dxp"}:
                JT.IsDxp=True
            else:
                JT.IsDxp = False
            return {"Res":"ok"}
        except Exception as e:
            Log.WriteLog('err:' + str(e))
            return {'msg': 'err:' + str(e)}

@server.route('/RunImage', methods=['post'])
def RunImage():
    if (request.method == 'POST'):
        try:
            imagestr = request.json.get('Image')
            page =request.json.get('page')
            image_byte = base64.b64decode(imagestr)
            image = np.frombuffer(image_byte, np.uint8)
            image_data = cv2.imdecode(image, cv2.IMREAD_COLOR)
            start = time.perf_counter()
            Result,detimg=JT.RunTool(image_data)
            _, img_encode = cv2.imencode('.jpg', detimg)
            data = img_encode.tobytes()
            bimg=base64.b64encode(data).decode()
            Log.WriteLog("Time:" + str(time.perf_counter() - start))
            return {"size":len(bimg),"Res":Result,"page":page,'img': bimg}
        except Exception as e:
            Log.WriteLog('err:' + str(e))
            return {'msg': 'err:' + str(e)}


@server.route('/RunFile', methods=['post'])
def RunFile():
    if (request.method == 'POST'):
        try:
            imgname = request.json.get('FileName')
            image = cv2.imread(imgname)
            page =request.json.get('page')
            start = time.perf_counter()
            Result, detimg = JT.RunTool(image)
            _, img_encode = cv2.imencode('.jpg', detimg)
            data = img_encode.tobytes()
            bimg = base64.b64encode(data).decode()
            Log.WriteLog("Time:" + str(time.perf_counter() - start))
            return {"size": len(bimg), "Res": Result, "page": page, 'img': bimg}
        except Exception as e:
            Log.WriteLog('err:' + str(e))
            return {'msg': 'err:' + str(e)}

def Test():
    global JT
    files,names=CvTool.get_all_files("./AudioLabs/Audio/P5")
    i=0
    for name in files:
        im=names[i]
        i+=1
        JT.imgname="./Simg/"+im.replace(".jpg","")
        print(name)
        img=cv2.imread(name)
        JT.RunTool(img)

if __name__ == '__main__':
    global JT
    Log.InitLog()
    Log.WriteLog("Start Server")
    JT=ImgProcess()
    #Test()
    server.config['JSON_AS_ASCII'] = False
    server.run('127.0.0.1',6000)
    #pip install pyclipper Pillow shapely opencv-python scipy onnxruntime flask psutil -i https://pypi.tuna.tsinghua.edu.cn/simple
