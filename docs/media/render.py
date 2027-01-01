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
def phone(name,x,y,w):
 a=Image.open(name+'.png').convert('RGB');a=a.resize((w,int(w*a.height/a.width)),Image.Resampling.LANCZOS)
 mask=Image.new('L',a.size);ImageDraw.Draw(mask).rounded_rectangle((0,0,w-1,a.height-1),w//12,255)
 box(x-6,y-6,w+12,a.height+12,w//12+6,'#498274');im.paste(a,(x,y),mask)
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
 txt(69,245,'Говорите.',103,white);txt(69,355,'Уже в тексте.',92,lime)
 txt(73,472,'Голосовой ввод для Android',36,white,False)
 txt(73,613,'APK  1,15 МБ     /     ARM64     /     Android 10+',24,lime)
start();hero(0);im.save('cover.png')
p=subprocess.Popen('ffmpeg -loglevel error -y -f rawvideo -pix_fmt rgb24 -s 1280x720 -r 30 -i - -c:v libx264 -preset veryfast -crf 17 -pix_fmt yuv420p -movflags +faststart DictFlow.mp4'.split(),stdin=subprocess.PIPE)
for f in range(750):
 t=f/30;start()
 if t<2.5 or t>=22:hero(t)
 elif t<16:
  chat=t>=11.5;u=t-(11.5 if chat else 2.5)
  brand()
  title='В чатах тоже' if chat else 'Нажмите на волну' if u<1.6 else 'Текст сразу в поле' if u<4 else 'Пауза. Уточняем слово' if u<6.2 else 'Переставьте курсор'
  txt(68,173,title,58,lime)
  box(70,240,1140,375,42,white)
  txt(123,300,'ЧАТ    /    АННА' if chat else 'ЗАМЕТКИ    /    ПЛАНЫ',22,green)
  if chat:
   box(120,340,490,70,30,'#deebe5');txt(145,376,'Успеешь на встречу?',31,dark,False)
   s='Буду через пять минут.'[:int(max(0,u-1.1)*15)];y=494
  else:
   y=406;s='Забронировать столик на пятницу'
   if u<4:s='Забронировать столик на пятнице'[:int(max(0,u-1.45)*16)]
   elif u<4.8:s=s[:-3]+('ице' if u<4.29 else 'иц' if u<4.37 else 'и' if u<4.45 else '' if u<4.61 else 'и' if u<4.7 else 'иц')
   elif u>=6.6:
    a='нам '[:int(max(0,u-7)*7)];s='Забронировать '+a+(' ' if 0<len(a)<4 else '')+'столик на пятницу'
  txt(123,y,s,44,dark,False)
  ln=lambda v:font(44,False).getlength(v)
  x=123+ln(s if chat or u<6.6 else 'Забронировать '+a)
  box(x,y-25,3,51,1,green)
  if not chat:
   if 3.5<u<5.6:box(123+ln('Забронировать столик на '),y+32,166,4,2,'#ef8753')
   tap(123+ln('Забронировать '),y,u-6.55)
  x=1086-int(780*ease((u-2.7)/.85)) if chat else 1060
  if u<1:
   box(x-44,489,88,88,44,green);wave(x,533,0,24,lime)
  else:
   box(x-95,486,190,102,36,dark);txt(x-24,511,'0:0'+str(int(u-1)),19,lime)
   for j in [0,10]:box(x-51+j,543,5,21,2,white)
   box(x+32,543,21,21,4,'#ff977a')
   for j in range(32):
    h=(4+17*abs(math.sin(u*9+j*.63)*math.cos(j*.17))) if not (4<u<6.8 and not chat) else 3
    box(78+j*8,667-h,4,h*2,2,lime)
  tap(x,533,u-.83)
  txt(723,668,'Перетащите за таймер' if chat else 'Демонстрация ввода',23,white,False)
  if not chat:
   z=1+.64*(ease((u-3.85)/.32)-ease((u-5.8)/.4))+.32*(ease((u-6.35)/.28)-ease((u-8.3)/.4))
   if z>1:
    cx=870 if u<6.3 else 470
    line=im.crop((105,352,1170,462))
    center=740 if u<6.3 else 350
    left=center*(1-1/z)
    im.paste(line.resize(line.size,Image.Resampling.BICUBIC,box=(left,55-55/z,left+1065/z,55+55/z)),(105,352))
 else:
  brand();i=int((t-16)//3);u=(t-16)%3
  phone(['installed','settings'][i],850+int(430*(1-ease(u/.39))),48,292)
  for j,line in enumerate([['Голос остаётся','на телефоне.'],['Облако','по желанию.']][i]):
   txt(70,230+91*j+int(60*(1-ease((u-j*.1)/.4))),line,80,[white,lime][j])
  for j,line in enumerate([['TinyASR  /  RU · EN · UK','Загрузка модели ≈ 36 МБ','TinyLID для авто RU + EN ≈ 3,9 МБ'],['Groq или свой API-ключ и сервер','Уточнение после остановки записи','Без ключа работает офлайн']][i]):txt(73,450+j*56,line,31,white,False)
 if f%15==0:im.resize((320,180)).save('/tmp/df%03d.jpg'%f)
 p.stdin.write(im.tobytes())
p.stdin.close();assert p.wait()==0
