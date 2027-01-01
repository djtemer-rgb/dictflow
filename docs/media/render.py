# macOS, Pillow and ffmpeg. Camera study: Shotcraft CrashZoomReal, Opuscar swiss-motion.
from PIL import Image,ImageDraw,ImageFont
from functools import lru_cache
import math,subprocess
green='#006956';dark='#092e27';lime='#cbffae';white='#f6faf5'
@lru_cache(None)
def font(s,b):return ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial'+(' Bold' if b else '')+'.ttf',s)
def txt(x,y,v,s,c=dark,b=True):d.text((x,y),v,font=font(s,b),fill=c,anchor='lm')
def box(x,y,w,h,r,c):d.rounded_rectangle((x,y,x+w,y+h),r,c)
def ease(x):
 x=min(1,max(0,x));return x*x*(3-2*x)
def wave(x,y,t,k,c):
 for j in range(-2,3):
  h=k*(.4+.6*abs(math.cos(j*.72+t*7)))
  box(x+j*k*.42-k*.11,y-h,k*.22,2*h,k*.1,c)
def tap(x,y,t):
 if 0<t<.52:
  r=12+54*t;d.ellipse((x-r,y-r,x+r,y+r),outline='#ff9163',width=int(7-10*t))
def start():
 global im,d
 im=Image.new('RGB',(1280,720),dark);d=ImageDraw.Draw(im)
def brand():
 wave(92,75,0,22,lime);txt(132,75,'DictFlow',34,white)
@lru_cache(None)
def device(name,w):
 a=Image.open(name+'-v5.png').convert('RGBA')
 return a.resize((w,round(w*a.height/a.width)),Image.Resampling.LANCZOS)
def phone(name,x,y,w):
 a=device(name,w)
 im.paste(a,(x,y),a)
start()
for i,(n,title) in enumerate(zip(['notes','installed','settings'],['Заметки','Модель','Настройки'])):
 x=93+i*416;txt(x,63,title,31,lime);phone(n,x,118,262)
im.save('screens.png')
def hero(t):
 brand()
 for j in range(57):
  x=732+j*10;h=18+100*math.sin(j*.06)**2*(1+math.sin(j*.17+t*3))
  box(x,359-h,4,h*2,2,green)
 phone('installed',850,46-int(6*math.sin(t*3)),294)
 txt(69,245,'Говорите.',103,white);txt(69,355,'Текст уже в поле.',74,lime)
 txt(73,472,'Голосовой ввод для Android',36,white,False)
 txt(73,613,'APK  1,15 МБ     /     ARM64     /     Android 10+',24,lime)
start();hero(0);im.save('cover.png')
p=subprocess.Popen('ffmpeg -loglevel error -y -f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i - -c:v libx264 -preset veryfast -crf 17 -pix_fmt yuv420p -movflags +faststart DictFlow.mp4'.split(),stdin=subprocess.PIPE)
for f in range(750):
 t=f/30;start()
 if t<2.5 or t>=22:hero(t)
 elif t<16:
  chat=t>=12.5;u=t-(12.5 if chat else 2.5)
  brand()
  title=('В чатах тоже' if chat else 'Нажмите на волну' if u<.95 else 'Потяните за таймер' if u<2.1 else 'Текст сразу в поле' if u<4.7 else 'На паузе уточняем окончание' if u<7 else 'Переставьте курсор' if u<8 else 'Продолжайте диктовать')
  txt(68,164,title,55,lime)
  box(70,226,1140,343,39,white)
  txt(117,282,'ЧАТ    /    АННА' if chat else 'ЗАМЕТКИ    /    ПЛАНЫ',22,green)
  if chat:
   box(114,334,457,66,29,'#deebe5');txt(142,367,'Успеешь на встречу?',31,dark,False)
   y=480;s='Буду через пять минут.'[:int(max(0,u-.44)*14)]
   cursor=s
  else:
   y=423;first='Забронировать ';end='столик на пятницу'
   s=first+end;cursor=s
   if u<4.7:
    s=(first+'столик на пятнице')[:int(max(0,u-2.23)*16)];cursor=s
   elif u<5.94:
    s=s[:-3]+('ице' if u<5.18 else 'иц' if u<5.28 else 'и' if u<5.38 else '' if u<5.63 else 'и' if u<5.76 else 'иц');cursor=s
   elif u>7.38:
    a='нам'[:int(max(0,u-8.1)*7)]
    cursor=first+a;s=cursor+(' ' if a else '')+end
  zoom=0 if chat else ease((u-4.45)/.45)-ease((u-6.47)/.48)
  size=round(47+18*zoom);ln=lambda v:font(size,False).getlength(v)
  left=116
  if not chat and 4.2<u<6.9:
   a=left+ln(first+'столик на ')
   color='#ffdfc8' if u<5.6 else '#cbf6d5'
   box(a-3,y-size*.66,max(12,ln(s.split()[-1])+9),size*1.35,12,color)
  if not chat and 8.25<u<9.72:
   box(left+ln(first)-4,y-32,ln(a)+11,65,10,'#cbf6d5')
  txt(left,y,s,size,dark,False)
  x=left+ln(cursor)
  box(x+2,y-size*.54,3,size*1.1,1,green)
  if not chat:tap(left+ln(first),y,u-7.31)
  x=1070
  drag=1 if chat else ease((u-1.06)/.83)
  y=round(487-196*drag)
  if not chat and u<.76:
   box(x-43,y-43,86,86,43,green);wave(x,y,0,25,lime)
  else:
   box(x-91,y-47,182,94,34,dark);txt(x-24,y-22,'0:0'+str(max(0,int(u-.76))),20,lime)
   for j in [0,10]:box(x-49+j,y+8,5,21,2,white)
   box(x+32,y+8,21,21,4,'#ff977a')
  if not chat:
   tap(x,y,u-.53)
   if .98<u<2.02:
    d.ellipse((x-29,y-51,x+29,y+7),outline='#ff996b',width=4)
    for k in range(1,7):
     yy=465-196*ease((u-1.06-.05*k)/.83)
     if yy>y+56:box(x-3,yy,6,6,3,'#ff996b')
  live=(.26<u<2.2 if chat else 2.1<u<4.65 or 7.98<u<8.76)
  waiting=not chat and u<2.1
  col=lime if live else '#a7cbc2'
  box(71,612,72,72,36,green if live else '#21483f')
  if live or waiting:
   box(100,626,14,26,7,col)
   d.arc((94,628,120,659),0,180,col,3);box(106,658,2,9,1,col);box(99,666,16,2,1,col)
  else:
   for j in (97,111):box(j,635,6,26,3,col)
  txt(163,648,'Вы говорите' if live else 'Микрофон' if waiting else 'Пауза',29,col)
  for j in range(79):
   h=3
   if live:
    h+=int(30*abs(math.sin(u*11-j*.26)*math.cos(j*.21-u*5))*(.36+.64*math.sin(j*.04)))
   box(397+j*10,648-h,5,h*2,2,col)
 else:
  brand();i=int((t-16)//3);u=(t-16)%3
  phone(['installed','settings'][i],850+int(430*(1-ease(u/.39))),48,292)
  for j,line in enumerate([['Голос остаётся','на телефоне.'],['Облако','по желанию.']][i]):
   txt(70,230+91*j+int(60*(1-ease((u-j*.1)/.4))),line,80,[white,lime][j])
  for j,line in enumerate([['TinyASR  /  RU · EN · UK','Загрузка модели ≈ 36 МБ','TinyLID для авто RU + EN ≈ 3,9 МБ'],['Groq или свой API-ключ и сервер','Уточнение после остановки записи','Без ключа работает офлайн']][i]):txt(73,450+j*56,line,31,white,False)
 if f%15==0:im.resize((320,180)).save('/tmp/df%03d.jpg'%f)
 p.stdin.write(im.tobytes())
p.stdin.close();assert p.wait()==0
