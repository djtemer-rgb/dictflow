package app.recflow;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import studio.t3mer.dictflow.R;
import studio.t3mer.dictflow.BuildConfig;

final class FloatMic extends ContextWrapper {
    static FloatMic instance;
    final Handler ui=new Handler(Looper.getMainLooper());
    WindowManager wm;
    WindowManager.LayoutParams pos;
    LinearLayout bar,controls;
    TextView preview;
    String partial="";
    org.json.JSONObject provider;
    boolean live,field,auto;
    volatile int cut;
    Capture capture;
    void seal(){
        if(capture!=null){
            cut=Math.max(cut,capture.count);
            if(BuildConfig.DEBUG)android.util.Log.d("DFQA","Manual boundary "+cut);
        }
    }
    String providerId;
    int originalY;
    final Runnable collapse=()->{if(!this.dead&&!this.recording)draw();};
    String language;
    SharedPreferences prefs;
    volatile boolean recording,paused,stopping,dead;
    boolean hide;
    TextView clock;
    volatile int seconds;
    int anchor;
    Writer.Target target;
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    FloatMic(Writer owner){super(owner);onCreate();}
    void message(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    public void onCreate(){

        prefs=Home.prefs(this);Ui.load(prefs);
        wm=getSystemService(WindowManager.class);
        pos=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        pos.gravity=Gravity.TOP|Gravity.LEFT;
        pos.x=anchor=prefs.getInt("x",getResources().getDisplayMetrics().widthPixels-dp(82));
        pos.y=originalY=prefs.getInt("y",dp(225));
        bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);bar.setOrientation(LinearLayout.VERTICAL);
        try{wm.addView(bar,pos);instance=this;draw();}
        catch(Exception e){dead=true;message(Ui.t("Не удалось показать кнопку диктовки","Could not show the dictation button"));}
    }
    void dismiss(){
        if(recording){hide=true;finish();}
        else onDestroy();
    }
    void finish(){stopping=true;draw();}
    public void onConfigurationChanged(android.content.res.Configuration config){if(instance==this)clamp();}
    void clamp(){
        android.util.DisplayMetrics m=getResources().getDisplayMetrics();
        bar.measure(0,0);
        pos.x=Math.max(0,Math.min(pos.x,m.widthPixels-bar.getMeasuredWidth()));
        pos.y=Math.max(0,Math.min(pos.y,m.heightPixels-bar.getMeasuredHeight()-dp(48)));
        wm.updateViewLayout(bar,pos);
    }
    void add(View v,int w,int h,String desc,Runnable run){
        controls.addView(v,dp(w),dp(h));
        draggable(v,desc,run);
    }
    void draggable(View v,String desc,Runnable run){
        v.setContentDescription(desc);
        v.setOnClickListener(x->run.run());
        v.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int a,b;boolean move;
            public boolean onTouch(View view,MotionEvent e){
                switch(e.getActionMasked()){
                    case 0:x=e.getRawX();y=e.getRawY();a=pos.x;b=pos.y;move=false;break;
                    case 2:
                        float dx=e.getRawX()-x,dy=e.getRawY()-y;
                        if(Math.hypot(dx,dy)>dp(6))move=true;
                        if(move){pos.x=a+(int)dx;pos.y=b+(int)dy;clamp();}
                        break;
                    case 1:
                        if(move)prefs.edit().putInt("x",anchor=pos.x).putInt("y",originalY=pos.y).apply();
                        else view.performClick();
                }
                return true;
            }
        });
    }
    TextView label(String s,int size,int color){
        TextView t=new TextView(this);t.setGravity(17);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;
    }
    void draw(){
        if(dead)return;
        ui.removeCallbacks(collapse);
        bar.removeAllViews();
        int d=prefs.getInt("sizeV2",36);
        preview=null;
        if(recording && prefs.getBoolean("preview",false)){
            preview=label("",15,0xffffffff);
            preview.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);preview.setPadding(dp(13),dp(10),dp(13),0);
            preview.setLines(3);
            bar.addView(preview,Math.min(dp(265),getResources().getDisplayMetrics().widthPixels-dp(20)),-2);
            showPartial();
        }
        clock=null;
        if(recording&&!stopping){
            clock=label("",14,paused?0xffffd383:0xffe6ffec);
            clock.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            clock.setFontFeatureSettings("tnum");clock.setPadding(0,dp(5),0,0);
            bar.addView(clock,dp(88),dp(25));
            draggable(clock,Ui.t("Время записи","Recording time"),()->{});tick();
        }
        controls=new LinearLayout(this);controls.setGravity(17);bar.addView(controls,-2,-2);
        bar.setBackground(Home.shape(recording?0xff113c35:0xff006454,dp(recording?22:60)));
        if(!recording){
            pos.x=anchor;pos.y=originalY;
            ImageView i=new ImageView(this);i.setImageResource(R.drawable.icon);
            add(i,d,d,Ui.t("Диктовать","Dictate"),this::start);
        }else if(stopping)add(label(provider!=null?Ui.t("Облако…","Cloud…"):Ui.t("Уточняю…","Refining…"),13,-1),88,48,Ui.t("Уточняю текст","Refining text"),()->{});
        else{
            d=44;
            add(new Symbol(paused?1:0),d,d,paused?Ui.t("Продолжить","Resume"):Ui.t("Пауза","Pause"),()->{paused=!paused;draw();});

            add(new Symbol(2),d,d,Ui.t("Стоп","Stop"),this::finish);
        }
        clamp();
    }
    class Symbol extends View{
        int type;
        Symbol(int t){super(FloatMic.this);type=t;}
        protected void onDraw(Canvas c){
            Paint p=new Paint(1);p.setColor(type==2?0xffff9582:0xffedffda);
            c.translate(getWidth()/2f,getHeight()/2f);
            float k=getWidth()/60f;c.scale(k,k);
            if(type==2)c.drawRoundRect(-10,-10,10,10,4,4,p);
            else if(type==0){for(int i:new int[]{-8,2})c.drawRoundRect(i,-10,i+6,10,2,2,p);}
            else{Path path=new Path();path.moveTo(-7,-11);path.lineTo(11,0);path.lineTo(-7,11);path.close();c.drawPath(path,p);}
        }
    }
    void tick(){
        if(clock==null)return;
        String t=String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
        clock.setText((provider==null?"":"☁ ")+t);
        clock.setContentDescription((paused?Ui.t("Пауза","Pause"):field?Ui.t("Ввод в поле","Typing into field"):Ui.t("Буфер обмена","Clipboard"))+" "+t);
    }
    void showPartial(){
        if(preview!=null){
            String line=partial.isEmpty()?(paused?Ui.t("Пауза","Pause"):Ui.t("Слушаю…","Listening…")):partial;
            if(provider!=null)line="☁  "+line;
            preview.setText(line);
            TextView shown=preview;
            shown.post(()->{if(shown.getLayout()!=null)shown.scrollTo(0,Math.max(0,shown.getLayout().getHeight()+shown.getPaddingTop()-shown.getHeight()));});
        }
    }
    void copied(String text,boolean copied){
        int duration=Home.popupSeconds(prefs)*1000;
        if(duration==0){draw();return;}
        bar.removeAllViews();bar.setBackground(Home.shape(0xff113c35,dp(22)));
        TextView content=label(text,16,Color.WHITE);
        content.setGravity(Gravity.START);content.setPadding(dp(16),dp(12),dp(16),0);
        ScrollView scroll=new ScrollView(this){
            protected void onMeasure(int width,int height){
                super.onMeasure(width,MeasureSpec.makeMeasureSpec(dp(158),MeasureSpec.AT_MOST));
            }
        };
        scroll.addView(content,-1,-2);bar.addView(scroll,Math.min(dp(280),getResources().getDisplayMetrics().widthPixels-dp(20)),-2);
        controls=new LinearLayout(this);controls.setGravity(17);bar.addView(controls,-2,-2);
        add(label(copied?Ui.t("Скопировано   ✓","Copied   ✓"):Ui.t("Копировать","Copy"),14,0xffc7f7b9),138,44,copied?Ui.t("Скопировать ещё раз","Copy again"):Ui.t("Копировать","Copy"),()->{Home.copy(this,text);draw();});
        add(label(Ui.t("Закрыть","Close"),14,Color.WHITE),84,44,Ui.t("Закрыть","Close"),this::draw);
        ImageView again=new ImageView(this);again.setImageResource(R.drawable.icon);
        add(again,36,36,Ui.t("Новая диктовка","New dictation"),this::start);
        if(duration>0){
            scroll.setOnTouchListener((v,e)->{
                ui.removeCallbacks(collapse);
                if(e.getActionMasked()==MotionEvent.ACTION_UP || e.getActionMasked()==MotionEvent.ACTION_CANCEL)ui.postDelayed(collapse,duration);
                return false;
            });
            ui.postDelayed(collapse,duration);
        }
        clamp();
    }
    void start(){
        if(recording || dead)return;
        if(Writer.service==null || !Writer.service.editing()){dismiss();return;}
        target=prefs.getBoolean("insert",true)?new Writer.Target(this):null;
        field=target!=null&&target.available();
        partial="";provider=null;live=prefs.getBoolean("live",true);
        cut=0;
        language=prefs.getString("mode","auto");
        auto=language.equals("auto") && Pack.bilingual(this);
        if(language.equals("auto")){
            language="ru";
            if(!auto)message(Ui.t("Пока используется русский. Для RU + EN загрузите TinyLID в настройках.","Using Russian for now. Download TinyLID in Settings for RU + EN."));
        }
        Vault vault=new Vault(this);
        String selected=providerId=vault.active();
        if(!selected.isEmpty()){
            try{provider=vault.get(selected);}catch(Exception e){message(Ui.t("Ключ недоступен. Использую TinyASR","Key unavailable. Using TinyASR"));}
        }
        seconds=0;recording=true;paused=stopping=false;draw();
        capture=new Capture();
        new Thread(this::listen,"DictFlow-ASR").start();
    }
    // One writer, one decoder. Publishing count makes all preceding PCM writes visible.
    class Capture extends Thread {
        final float[] samples=new float[16000*180];
        volatile int count;
        volatile boolean done,failed,cancel;
        public void run(){
            AudioRecord mic=null;
            try{
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
                File test=new File(getFilesDir(),"qa.pcm");
                boolean replay=BuildConfig.DEBUG && test.isFile();
                if(!replay){
                    if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){failed=true;return;}
                    mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,
                        Math.max(64000,AudioRecord.getMinBufferSize(16000,16,2)*4));
                }
                try(FileInputStream in=replay?new FileInputStream(test):null){
                    short[] buf=new short[800];byte[] bytes=new byte[1600];int index=0;
                    while(!dead&&!stopping&&!cancel&&index<samples.length){
                        if(paused){
                            if(mic!=null&&mic.getRecordingState()==3)mic.stop();
                            Thread.sleep(35);continue;
                        }
                        int n;
                        if(in!=null){
                            Thread.sleep(50);n=in.read(bytes)/2;if(n<=0)break;
                            java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(buf,0,n);
                        }else{
                            if(mic.getRecordingState()!=3)mic.startRecording();
                            n=mic.read(buf,0,Math.min(buf.length,samples.length-index));
                            if(n<=0)throw new IOException();
                        }
                        if(paused)continue;
                        for(int i=0;i<n;i++)samples[index++]=buf[i]/32768f;
                        count=index;
                        if(count/16000!=seconds){seconds=count/16000;ui.post(FloatMic.this::tick);}
                    }
                }
            }catch(Exception e){failed=true;}
            finally{if(mic!=null)mic.release();done=true;}
        }
    }
    void deliver(String next,int tag){
        if(dead || tag!=cut || stopping || !recording)return;
        partial=next;showPartial();
        if(live && target!=null){
            field=target.update(next,false,tag);tick();
            if(!field && tag==cut && !target.selection && SystemClock.uptimeMillis()<target.settle){
                ui.postDelayed(()->{
                    if(!dead && !stopping && recording && tag==cut && partial.equals(next) && target!=null)
                        field=target.update(next,false,tag);
                },350);
            }
        }
    }
    void listen(){
        String draft="",result="",error="",tail="";
        Capture audio=capture;audio.start();
        int generation=0;
        try(TinyAsr engine=new TinyAsr(Pack.dir(this),language)){
            if(auto)engine.enableAuto(Pack.dir(this));
            PhraseDecoder decoder=new PhraseDecoder(engine,audio.samples,auto,prefs.getBoolean("second",true));
            String sent="";
            while(!dead){
                int mark=cut;
                if(mark!=generation){decoder.edit(mark);generation=mark;sent="";}
                boolean done=audio.done;
                int available=audio.count;
                if(available-decoder.read>=3200 || ((done||paused)&&available>decoder.read)){
                    decoder.accept(Math.min(decoder.read+6400,available));
                    String next=decoder.text();
                    draft=decoder.transcript();tail=next;
                    if(!next.isEmpty()&&!next.equals(sent)){
                        sent=next;
                        int tag=generation;
                        ui.post(()->deliver(next,tag));
                    }
                }else if(done)break;
                else Thread.sleep(20);
            }
            if(dead)return;
            stopping=true;ui.post(this::draw);
            decoder.finishPhrase();
            draft=decoder.transcript();tail=decoder.text();
            if(audio.failed)error=Ui.t("Проверьте доступ к микрофону","Check microphone permission");
        }catch(Exception|LinkageError e){
            error=Ui.t("Проверьте микрофон и модель","Check the microphone and model");
            if(BuildConfig.DEBUG)android.util.Log.e("DFQA","Decoder",e);
        }finally{audio.cancel=true;try{audio.join();}catch(InterruptedException ignored){}}
        if(dead)return;
        if(provider!=null && audio.count>=4800 && !audio.failed && providerId.equals(new Vault(this).active())){
            try{result=Vault.transcribe(provider,audio.samples,audio.count,auto?"":language);}
            catch(Exception e){
                String code=e.getMessage();
                error=Ui.t("Облако недоступно","Cloud unavailable")+(code!=null&&code.matches("HTTP [0-9]{3}")?" · "+code:"")+Ui.t(". Использован TinyASR",". Used TinyASR");
            }
        }
        Arrays.fill(audio.samples,0);
        String text=result.isEmpty()?draft:result,warning=error;
        // A cloud rewrite covers the complete recording. Never apply it over a manual revision.
        String insertion=generation==0?text:tail;
        int tag=generation;
        ui.post(()->{
            if(dead)return;
            if(!text.isEmpty() && prefs.getBoolean("history",true))History.dictate(this,text);
            if(target!=null)target.observe();
            long wait=target==null?0:Math.max(0,target.settle-SystemClock.uptimeMillis()+5);
            ui.postDelayed(()->complete(insertion,text,warning,tag),wait);
        });
    }
    private void complete(String insertion,String text,String warning,int tag){
            if(dead)return;
            boolean wrote=target!=null && target.update(insertion,true,tag);
            ui.postDelayed(()->{
                if(dead)return;
                boolean failed=!text.isEmpty() && (!wrote||!target.confirmed(insertion));
                boolean clipboard=!text.isEmpty() && prefs.getBoolean("copyAfter",true);
                if(text.isEmpty())message(warning.isEmpty()?Ui.t("Речь не распознана","No speech recognized"):warning);
                else{
                    if(clipboard)Home.copy(this,text);
                    if(!failed && warning.isEmpty()&&!clipboard)message(Ui.t("Текст вставлен","Text inserted"));
                    if(failed&&!clipboard)message(Ui.t("Не удалось вставить текст","Could not insert text"));
                    if(!warning.isEmpty())message(warning);
                }
                recording=false;paused=false;stopping=false;partial="";provider=null;target=null;capture=null;
                if(hide)onDestroy();
                else if(failed)copied(text,clipboard);
                else draw();
                if(Writer.service!=null)Writer.service.syncSoon();
                Home.refresh();
            },wrote?170:0);
    }
    public void onDestroy(){
        dead=true;instance=null;ui.removeCallbacksAndMessages(null);
        if(bar!=null && bar.isAttachedToWindow())wm.removeView(bar);
    }
}
