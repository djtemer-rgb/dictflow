"""Generate English artwork using the same timeline as the Russian edition."""
from pathlib import Path
import subprocess
source=Path('render.py').read_text()
labels={
"name+'-v5.png'":"'en-'+name+'-v5.png'",
'Говорите.':'Speak.', "Текст уже в поле.',74":"Your words appear.',66",
'Голосовой ввод для Android':'Offline voice typing for Android','1,15 МБ':'1.15 MB',
'Заметки':'Notes','Модель':'Model','Настройки':'Settings',
'В чатах тоже':'Works in chats, too','Нажмите на волну':'Tap the waveform','Потяните за таймер':'Drag the timer up','Текст сразу в поле':'Words appear as you speak','На паузе уточняем окончание':'Pause to let DictFlow refine the text','Переставьте курсор':'Move the cursor','Продолжайте диктовать':'Keep talking',
'ЧАТ    /    АННА':'CHAT    /    ANNA','ЗАМЕТКИ    /    ПЛАНЫ':'NOTES    /    PLANS','Успеешь на встречу?':'Will you make it on time?', 'Буду через пять минут.':'I’ll be there in five.',
'Забронировать ':'Book ','столик на пятницу':'a table for Friday','столик на пятнице':'a table for fried','столик на ':'a table for ',
'нам':'us','Вы говорите':'Speaking','Микрофон':'Microphone','Пауза':'Pause',
'Голос остаётся':'Audio stays','на телефоне.':'on your phone.','Облако':'Cloud access','по желанию.':'is optional.',
'Загрузка модели ≈ 36 МБ':'Model download ≈ 36 MB','TinyLID для авто RU + EN ≈ 3,9 МБ':'Auto RU + EN detection ≈ 3.9 MB','Groq или свой API-ключ и сервер':'Use Groq or your own endpoint','Уточнение после остановки записи':'Refine text after recording stops','Без ключа работает офлайн':'Offline mode needs no API key',
'cover.png':'cover-en.png','screens.png':'screens-en.png','DictFlow.mp4':'DictFlow-en.mp4',
}
start=source.index('s=s[:-3]')
source=source[:start]+"""s=first+'a table for '+('fried' if u<5.18 else 'frie' if u<5.28 else 'fri' if u<5.38 else '' if u<5.63 else 'Fri' if u<5.76 else 'Frida')"""+source[source.index(';cursor=s',start):]
for ru,en in labels.items():
 assert ru in source,ru
 source=source.replace(ru,en)
exec(compile(source,'render.py','exec'))
subprocess.run(['ffmpeg','-loglevel','error','-y','-ss','2.5','-t','13.5','-i','DictFlow-en.mp4','-filter_complex','fps=16,scale=900:-2:flags=lanczos,split[a][b];[a]palettegen=max_colors=128[p];[b][p]paletteuse=dither=none','demo-en.gif'],check=True)
