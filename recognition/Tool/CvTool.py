import math
import cv2
import numpy as np
import os

def calculate_angle(line):
    rho, theta = line[0]
    angle = math.degrees(theta)
    if angle < 45:
        angle = 90 - angle
    else:
        angle = angle - 90
    return angle

def GetContours(binary,contour,rect):
    hq,wq=binary.shape
    x, y, w, h=rect
    x=(wq/2)-(w/4)
    x2=(wq/2)+(w/4)
    y=h/2
    u=[]
    for p in contour:
        px,py=p[0][::]
        if px>x and px <x2 and py<y:
            u.append([[px,py]])

    d = []
    for p in contour:
        px, py = p[0][::]
        if px > x and px < x2 and py > y:
            d.append([[px, py]])

    return np.array(u),np.array(d)

def GetMaxContours(contours):
    maxc=0
    mc=None
    for c in contours:
        area = cv2.contourArea(c)
        if area>maxc:
            maxc=area
            mc=c
    #print("maxc",maxc)
    return mc


def GetAngle(image,k,T):
    gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)
    _, binary = cv2.threshold(gray, T, 255, cv2.THRESH_BINARY + cv2.THRESH_OTSU)
    kernel = np.ones((15, 15), np.uint8)
    #binary = cv2.dilate(binary, kernel, iterations=1)
    contours, _ = cv2.findContours(binary, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    xcontour = GetMaxContours(contours)
    u,d=GetContours(binary, xcontour,cv2.boundingRect(xcontour))
    #rect = cv2.minAreaRect(xcontour)

    [vx, vy, x, y] = cv2.fitLine(u, cv2.DIST_L2, 0, 0.01, 0.01)
    ua = np.arctan2(vy, vx) * 180 / np.pi

    [vx, vy, x, y] = cv2.fitLine(d, cv2.DIST_L2, 0, 0.01, 0.01)
    da = np.arctan2(vy, vx) * 180 / np.pi
    angle=ua
    if abs(angle)>abs(da):
        angle=da
    if abs(angle) >45:
       if angle>0:
           angle=90-angle
       else:
           angle = 90 + angle
    #print(ua,da)
    #gray = cv2.cvtColor(binary, cv2.COLOR_GRAY2BGR)
   # cv2.drawContours(gray, [u], -1, (0, 255, 0), 2)
   # cv2.drawContours(gray, [d], -1, (0, 255, 0), 2)
    #cv2.imshow("2",gray)
   # cv2.waitKey(0)

    return angle[0]

def GetXYWH(images,k,T):
    (h, w) = images.shape[:2]
    py = int(h / 3)
    px = int(w / 3)
    ph = int(h / 3)
    pw = int(w / 3)
    YH = images[0:0 + h, px:px + pw]
    XW = images[py:py + ph, 0:0 + w]

    _, Ybinary = cv2.threshold(YH, T, 255, cv2.THRESH_BINARY+ cv2.THRESH_OTSU)
    Ycontours, _ = cv2.findContours(Ybinary, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)

    _, Xbinary = cv2.threshold(XW, T, 255, cv2.THRESH_BINARY+ cv2.THRESH_OTSU)
    Xcontours, _ = cv2.findContours(Xbinary, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)

    if not Ycontours:
        return None
    if not Xcontours:
        return None
    xcontour = max(Xcontours, key=cv2.contourArea)
    ycontour = max(Ycontours, key=cv2.contourArea)

    x1, y1, w1, h1 = cv2.boundingRect(xcontour)
    x2, y2, w2, h2 = cv2.boundingRect(ycontour)

    #cv2.imshow("1",Ybinary)
    #cv2.imshow("2",Xbinary)
    #cv2.waitKey(0)

    return x1,y2,w1,h2

def GetRectImage(image,k,T):

    h,w,_ = image.shape
    new_size = (w // 2, h // 2)
    r_img = cv2.resize(image, new_size, interpolation=cv2.INTER_AREA)
    # Note: the half-size image is rotated inside a full-size canvas, so the crop that comes out is
    # about half resolution. The detectors were tuned on exactly this, so keep it.
    gray = cv2.cvtColor(r_img, cv2.COLOR_BGR2GRAY)
    try:
        angle = GetAngle(r_img, k, T)
    except Exception:
        angle = 0.0  # no clear page outline (e.g. a tight scan): don't rotate
    center = (w // 2, h // 2)
    M = cv2.getRotationMatrix2D(center, angle, 1.0)
    rotated = cv2.warpAffine(gray, M, (w, h), flags=cv2.INTER_CUBIC, borderMode=cv2.BORDER_REPLICATE)
    box = GetXYWH(rotated, k, T)
    if box is None:
        return rotated, T  # crop failed: keep the whole straightened page instead of crashing
    x, y, w, h = box
    crimage = rotated[y:y + h, x:x + w]
    return crimage, T

def GetRotatedPage(image, k=0, T=0, full=False):
    """Straighten the page at the same half resolution as GetRectImage, without cropping.
    full=True gives the same page at full resolution (every coordinate doubled), for reading small text.

    Grand-staff detection (SegDet) is more reliable on phone photos when the page is not cropped,
    because the brightness-based crop can cut off the edge of the music under uneven lighting.
    """
    h, w, _ = image.shape
    r_img = cv2.resize(image, (w // 2, h // 2), interpolation=cv2.INTER_AREA)
    gray = cv2.cvtColor(r_img, cv2.COLOR_BGR2GRAY)
    try:
        angle = GetAngle(r_img, k, T)
    except Exception:
        angle = 0.0
    if full:
        w, h = w // 2 * 2, h // 2 * 2
        M = cv2.getRotationMatrix2D((w // 4 * 2, h // 4 * 2), angle, 1.0)
        page = cv2.cvtColor(image[:h, :w], cv2.COLOR_BGR2GRAY)
        return cv2.warpAffine(page, M, (w, h), flags=cv2.INTER_CUBIC, borderMode=cv2.BORDER_REPLICATE), T
    M = cv2.getRotationMatrix2D((w // 4, h // 4), angle, 1.0)
    return cv2.warpAffine(gray, M, (w // 2, h // 2), flags=cv2.INTER_CUBIC, borderMode=cv2.BORDER_REPLICATE), T

def GetRowsRect(image):
    (h, w) = image.shape[:2]
    s=int(h/4)
    rect=[]
    for i in[0,1,2,3]:
        x=0
        y=s*i
        rect.append([x,y,w,s])
    return rect

def GetColsPoint(image):
    (h, w) = image.shape[:2]
    X2P=25
    X1P=25
    columns=25
    step = ((w - X2P - X1P) / columns)
    px=[]
    of=10
    for i in range(columns):
        if i<10:
           x = (X1P + 0.05 * step + i * step)-(of-i)
        else:
           x = (X1P + 0.05 * step + i * step)
        px.append(int(x))
    return px

def get_all_files(directory):
    files = []
    names=[]
    for root, dirs, filenames in os.walk(directory):
        for filename in filenames:
            file_path = os.path.join(root, filename)
            files.append(file_path)
            names.append(filename)
    return files,names

def RGetRectImage(img,t):
    h, w, _ = img.shape
    cimg = img[0:0 + 50, 0:0 + w]
    cgray = int(np.mean(cimg)/3)
    if cgray >40:
        cgray=35
    if cgray<5:
        cgray=5
    print("t=", t)
    img,t= GetRectImage(img, 0, cgray)
    print("cgray=",cgray)
    return img

def PutText(image,text,px,py,ok,fs=1):
    font = cv2.FONT_HERSHEY_SIMPLEX
    font_scale = fs
    if ok==1:
       color = (255, 255, 255)
    else:
        color = (0, 0, 255)
    thickness = 1
    line_type = cv2.LINE_AA
    cv2.putText(image, text, (px,py), font, font_scale, color, thickness, line_type)