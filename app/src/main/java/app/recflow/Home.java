package app.recflow;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import studio.t3mer.dictflow.R;

public class Home extends Activity {
    static Home active;
    static final int ink=0xff142822,muted=0xff596862,green=0xff006454,paper=0xfff3f5f3,mint=0xffe6eeea,white=-1;
    SharedPreferences p;
    LinearLayout root,body;
    ScrollView scroll;
    int page; boolean manual;

    TextView progress;
    Handler h=new Handler(Looper.getMainLooper());
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("settings",0);}
    static SharedPreferences notes(Context c){return c.getSharedPreferences("notes",0);}
    static void save(Context c,long id,String text){notes(c).edit().putString(""+id,text).apply();}
    static void copy(Context c,String text){
        ClipData data=ClipData.newPlainText("DictFlow",text);
        c.getSystemService(ClipboardManager.class).setPrimaryClip(data);
        if(Build.VERSION.SDK_INT<33)Toast.makeText(c,"Скопировано",0).show();
    }
    static void refresh(){if(active!=null)active.render(true);}
    static GradientDrawable shape(int color,int r){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(r);return g;
    }
    int d(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    LinearLayout box(boolean row){
        LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);l.setGravity(16);return l;
    }
    <T extends View>T put(LinearLayout l,T v,int top){
        LinearLayout.LayoutParams a=l.getOrientation()==0?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
        a.topMargin=d(top);l.addView(v,a);return v;
    }
    TextView text(LinearLayout l,String s,int size,int color,int margin){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(d(2),1);
        t.setTypeface(Typeface.create(Typeface.SANS_SERIF,size>=18?600:400,false));return put(l,t,margin);
    }
    TextView button(LinearLayout l,String s,boolean fill,Runnable r){
        TextView t=text(l,s,15,fill?white:green,l.getOrientation()==0?0:10);
        t.setGravity(17);t.setTypeface(Typeface.create("sans-serif-medium",0));
        t.setMinHeight(d(48));t.setPadding(d(5),d(8),d(5),d(8));
        t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x25000000),shape(fill?green:mint,d(16)),null));
        t.setOnClickListener(v->r.run());return t;
    }
    LinearLayout card(){
        LinearLayout l=put(body,box(false),14);l.setBackground(shape(white,d(22)));
        l.setPadding(d(18),d(14),d(18),d(14));return l;
    }
    void gap(LinearLayout row){row.addView(new View(this),d(6),1);}
    void hint(LinearLayout l,String s){text(l,s,14,muted,6);}
    void toggle(LinearLayout l,String label,String key,boolean def){
        Switch sw=put(l,new Switch(this),6);sw.setText(label);sw.setTextSize(16);sw.setTextColor(ink);
        sw.setMinHeight(d(48));sw.setChecked(p.getBoolean(key,def));
        sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{green,muted}));
        sw.setTrackTintList(android.content.res.ColorStateList.valueOf(0xffaecbc1));
        sw.setOnCheckedChangeListener((v,on)->{
            SharedPreferences.Editor change=p.edit().putBoolean(key,on);
            if(!on && key.equals("copyAfter"))change.putBoolean("insert",true);
            if(!on && key.equals("insert"))change.putBoolean("copyAfter",true);
            change.apply();
            if(key.equals("extended") && Writer.service!=null)Writer.service.syncSoon();
            if(key.equals("copyAfter")||key.equals("insert"))render(true);
            if(key.equals("preview")&&FloatMic.instance!=null&&FloatMic.instance.recording)FloatMic.instance.draw();
        });
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        p=prefs(this);
        if(!p.contains("sizeV2"))p.edit().putInt("sizeV2",p.getInt("size",60)==48?24:p.getInt("size",60)==72?48:36).apply();
        page=b!=null?b.getInt("page"):Pack.ready(this)?0:1;
        root=box(false);root.setBackgroundColor(paper);
        getWindow().getDecorView().setSystemUiVisibility(0x2010);
        root.setOnApplyWindowInsetsListener((v,w)->{v.setPadding(d(18),w.getSystemWindowInsetTop()+d(12),d(18),w.getSystemWindowInsetBottom()+d(8));return w;});
        setContentView(root);
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("page",page);}
    protected void onResume(){
        super.onResume();active=this;
        if(Pack.ready(this)&&!Pack.bilingual(this)&&"auto".equals(p.getString("mode","auto"))&&Pack.lidStatus.isEmpty())
            Pack.fetchDetector(getApplicationContext(),null);
        if(Writer.service!=null)Writer.service.syncSoon();
        render(true);
    }
    protected void onPause(){active=null;h.removeCallbacksAndMessages(null);super.onPause();}
    void go(int n){page=n;render(false);}
    void render(boolean keep){
        int offset=keep && scroll!=null?scroll.getScrollY():0;
        h.removeCallbacksAndMessages(null);
        root.removeAllViews();
        LinearLayout top=put(root,box(true),0);
        ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.icon);top.addView(mark,d(33),d(33));
        text(top,"  DictFlow",19,ink,0);
        TextView state=text(top,!new Vault(this).active().isEmpty()?"●  Облако":enabled()?"●  Авто":Pack.ready(this)?"●  Офлайн":"",13,green,0);state.setGravity(21);
        scroll=new ScrollView(this);scroll.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,-1,0);((LinearLayout.LayoutParams)scroll.getLayoutParams()).weight=1;
        body=box(false);body.setPadding(0,d(16),0,d(24));scroll.addView(body,-1,-2);
        String[] tabs={"Заметки","Модель","Настройки"};
        LinearLayout head=put(body,box(true),0);
        TextView title=text(head,tabs[page],31,ink,0);title.setLetterSpacing(-.035f);
        if(page==0)icon(head,3,"Создать заметку",()->edit("",""));
        if(page==0)history();else if(page==1)model();else settings();
        LinearLayout nav=put(root,box(true),4);
        nav.setBackground(shape(white,d(26)));nav.setPadding(d(4),d(4),d(4),d(4));
        for(int i=0;i<3;i++){
            int n=i;
            TextView t=text(nav,tabs[i],12,i==page?green:muted,0);t.setGravity(17);t.setPadding(0,d(7),0,d(6));
            t.setCompoundDrawablesWithIntrinsicBounds(null,new Art(this,i,t.getCurrentTextColor()),null,null);
            t.setCompoundDrawablePadding(d(3));t.setOnClickListener(v->go(n));t.setSelected(page==i);
            if(i==page)t.setBackground(shape(mint,d(22)));
        }
        scroll.post(()->scroll.scrollTo(0,offset));
    }
    void row(LinearLayout l,String label,int id,Runnable action){
        TextView t=text(l,label,16,ink,0);t.setGravity(16);t.setMinHeight(d(50));
        t.setCompoundDrawablesWithIntrinsicBounds(null,null,new Art(this,id,muted),null);
        t.setOnClickListener(v->action.run());
    }
    void link(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(Exception e){copy(this,url);}
    }
    void icon(LinearLayout l,int n,String label,Runnable task){
        ImageView v=new ImageView(this);v.setImageDrawable(new Art(this,n,n==6?0xffad4236:green));
        v.setScaleType(ImageView.ScaleType.CENTER);v.setBackground(shape(mint,d(24)));
        v.setContentDescription(label);v.setOnClickListener(x->task.run());l.addView(v,d(48),d(48));
    }
    void model(){
        boolean installed=Pack.ready(this);
        LinearLayout l=card();
        l.setBackground(shape(ink,d(28)));l.setPadding(d(22),d(22),d(22),d(20));
        text(l,"TinyASR",28,white,0).setLetterSpacing(-.02f);
        text(l,"Telegram   /   INT4    ·    RU   EN   UK",13,0xffbbd3c9,3);
        put(l,new Art.Signal(this),8).getLayoutParams().height=d(104);
        text(l,installed?"Установлено   ·   "+(Pack.bilingual(this)?"45,7":"41,3")+" МБ":"Распознавание на устройстве",16,white,6);
        if(Pack.busy){
            progress=text(l,Pack.status,14,white,12);
            h.post(new Runnable(){public void run(){
                progress.setText(Pack.status);if(Pack.busy)h.postDelayed(this,250);else render(true);
            }});
        }else{
            TextView action=button(l,installed?"Настроить диктовку":"Скачать  ·  40 МБ",true,()->{
                if(installed)go(2);else{Pack.install(getApplicationContext(),null);render(true);}
            });
            action.setTextColor(ink);action.setBackground(shape(0xffc7f7b9,d(24)));
            if(!Pack.status.isEmpty())text(l,Pack.status,14,0xffffc9bf,10);
        }
        hint(body,!new Vault(this).active().isEmpty()?"Включено облачное уточнение. После стопа запись будет отправлена провайдеру.":installed?"Аудио остаётся на телефоне. Модель загружается в память на время диктовки.":"После установки можно диктовать без интернета.");
        if(!installed&&!Pack.busy){
            LinearLayout alt=card();
            row(alt,"Скачать через Hugging Face",8,()->{Pack.install(getApplicationContext(),Collections.emptyList());render(true);});
            row(alt,"Выбрать три файла",8,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true),3));
        }
        if(installed&&!Pack.bilingual(this))detectorControls(card());
        new Profiles(this).show();
        LinearLayout more=card();
        row(more,"Файлы и источники",manual?5:7,()->{manual=!manual;render(true);});
        if(manual){
        hint(more,"Для ручной установки выберите вместе первые три файла. TinyLID можно импортировать отдельно для автоматического выбора языка. Подойдут и распакованные файлы этой версии.");
        hint(more,"При выборе Hugging Face оттуда загружаются веса. Детектор речи и разметка абзацев — с GitHub.");
        String base="https://github.com/dkaraush/tinyasr/tree/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models";
        for(String file:new String[]{"en-ru-uk.tzf.gz","silero_vad.onnx.gz","tinypar.tpar.gz","tinylid.bin.gz"})
            button(more,file+"  ↗",false,()->link(base.replace("github.com","raw.githubusercontent.com").replace("/tree/","/")+"/"+file));
        button(more,"Telegram · Hugging Face  ↗",false,()->link("https://huggingface.co/TelegramMessenger/TinyASR/tree/main/models"));
        hint(more,"В каталоге могут быть другие версии. Для tinypar используйте ссылку выше. Произвольные модели не поддерживаются.");
        }
        row(more,"Лицензии и авторы",8,()->{
            AlertDialog licenses=new AlertDialog.Builder(this).setTitle("DictFlow 0.2.3")
            .setMessage(Pack.read(this,"tinyasr/ATTRIBUTION.txt")+"\n"+Pack.read(this,"tinyasr/SILERO-LICENSE")+"\n"+Pack.read(this,"tinyasr/LICENSE")).setPositiveButton("Закрыть",null).show();
            licenses.getWindow().setBackgroundDrawable(shape(white,d(26)));
        });
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==4 && result==RESULT_OK && data!=null && data.getData()!=null)Pack.fetchDetector(getApplicationContext(),data.getData());
        if(request==3 && result==RESULT_OK && data!=null){
            List<Uri> files=new ArrayList<>();
            if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)files.add(data.getClipData().getItemAt(i).getUri());
            else if(data.getData()!=null)files.add(data.getData());
            Pack.install(getApplicationContext(),files);
        }
    }
    void enable(){
        if(!Pack.ready(this)){go(1);return;}
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0){
            requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},7);
        }else{
            p.edit().putBoolean("enabled",true).apply();
            if(Writer.service==null)startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            else Writer.service.syncSoon();
            render(true);
        }
    }
    boolean enabled(){
        return Pack.ready(this)&&p.getBoolean("enabled",true)&&Writer.service!=null&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==0;
    }
    public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code==7 && results.length>0 && results[0]==0)enable();
        else Toast.makeText(this,"Для диктовки разрешите доступ к микрофону",1).show();
    }
    void power(LinearLayout l){
        button(l,enabled()?"Выключить диктовку":Pack.ready(this)?"Включить диктовку":"Установить модель",true,()->{
            if(enabled()){
                p.edit().putBoolean("enabled",false).apply();
                if(FloatMic.instance!=null)FloatMic.instance.dismiss();
                render(true);
            }else enable();
        });
    }
    void detectorControls(LinearLayout l){
        hint(l,Pack.lidStatus.isEmpty()?"Для режима RU + EN нужен TinyLID · 3,9 МБ. Пока используется русский.":Pack.lidStatus);
        if(!Pack.downloading){
            button(l,"Скачать TinyLID",true,()->{Pack.fetchDetector(getApplicationContext(),null);render(true);});
            row(l,"Импортировать TinyLID",8,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),4));
        }
    }
    static int popupSeconds(SharedPreferences prefs){
        return prefs.getInt("popupSeconds",prefs.getBoolean("result",true)?2:0);
    }
    void popup(LinearLayout l){
        String[] names={"Не показывать","1 секунда","2 секунды","5 секунд","10 секунд","До закрытия"};
        int[] values={0,1,2,5,10,-1};int selected=2;
        for(int i=0;i<values.length;i++)if(values[i]==popupSeconds(p))selected=i;
        final int current=selected;
        row(l,"После копирования · "+names[current],7,()->{
            AlertDialog dlg=new AlertDialog.Builder(this).setTitle("Показывать копию")
                .setSingleChoiceItems(names,current,(v,k)->{p.edit().putInt("popupSeconds",values[k]).apply();v.dismiss();render(true);})
                .setNegativeButton("Отмена",null).show();
            dlg.getWindow().setBackgroundDrawable(shape(white,d(26)));
        });
    }
    void settings(){
        LinearLayout l=card();text(l,"Плавающая кнопка",19,ink,0);
        hint(l,"Кнопка появляется при установке курсора. Для перемещения перетащите её за значок или таймер.");
        LinearLayout preview=put(l,box(true),14);preview.setGravity(17);
        ImageView sample=new ImageView(this);sample.setImageResource(R.drawable.icon);
        int size=d(p.getInt("sizeV2",36));preview.addView(sample,size,size);
        LinearLayout sizes=put(l,box(true),12);sizes.setBackground(shape(mint,d(18)));sizes.setPadding(d(3),d(3),d(3),d(3));
        for(int n:new int[]{24,36,48}){
            if(n!=24)gap(sizes);
            TextView item=button(sizes,n==24?"Малая":n==36?"Средняя":"Большая",p.getInt("sizeV2",36)==n,()->{
                p.edit().putInt("sizeV2",n).apply();if(FloatMic.instance!=null)FloatMic.instance.draw();render(true);
            });item.setTextSize(14);item.setMinHeight(d(42));if(p.getInt("sizeV2",36)==n){item.setBackground(shape(white,d(15)));item.setTextColor(ink);}
        }
        toggle(l,"Во всех редакторах","extended",true);
        hint(l,"Учитывать клавиатуру в заметках и других нестандартных полях. Если выключить, кнопка останется в обычных полях ввода.");
        power(l);
        LinearLayout insert=card();text(insert,"Ввод текста",19,ink,0);
        toggle(insert,"Вставлять в поле","insert",true);
        toggle(insert,"Вводить по ходу речи","live",true);
        toggle(insert,"Текст над таймером","preview",false);
        toggle(insert,"Копировать после стопа","copyAfter",true);
        if(p.getBoolean("copyAfter",true))popup(insert);
        hint(insert,p.getBoolean("copyAfter",true)?"В буфер попадёт полная расшифровка, как в истории. Окно с копией появится, если текст не вставлен.":"Диктовка не меняет буфер обмена. При ошибке вставки текст можно скопировать вручную.");
        button(insert,Writer.service==null?"Подключить службу":"Служба подключена  ↗",false,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        if(Writer.service==null)hint(insert,"Выберите DictFlow в специальных возможностях.");
        LinearLayout proc=card();text(proc,"Распознавание",19,ink,0);
        boolean auto="auto".equals(p.getString("mode","auto"));
        button(proc,"Авто  ·  Русский + English"+(auto?"   ✓":""),auto,()->{
            p.edit().putString("mode","auto").apply();
            Pack.fetchDetector(getApplicationContext(),null);render(true);
        });
        if(auto){
            hint(proc,"Язык определяется по фразам. При смене языка сделайте короткую паузу в речи.");
            if(Pack.ready(this)&&!Pack.bilingual(this))detectorControls(proc);
        }
        LinearLayout langs=put(proc,box(true),12);
        for(String code:new String[]{"ru","en","uk"}){
            if(!code.equals("ru"))gap(langs);
            button(langs,code.toUpperCase(Locale.ROOT),p.getString("mode","auto").equals(code),()->{p.edit().putString("mode",code).apply();render(true);});
        }
        toggle(proc,"Второй проход TinyASR","second",true);
        hint(proc,"До 3 минут речи за раз. Уточнение меняет только диктовку после последней ручной правки. На телефоне аудиофайл не сохраняется.");
        toggle(proc,"Сохранять заметки","history",true);
        row(proc,"Провайдеры и ключи",8,()->{go(1);scroll.post(()->scroll.scrollTo(0,d(355)));});
    }
    void history(){
        Map<String,?> map=notes(this).getAll();
        if(!map.isEmpty() && !enabled())power(body);
        if(map.isEmpty()){
            LinearLayout empty=card();
            LinearLayout a=put(empty,box(false),0);a.setBackground(shape(ink,d(20)));
            put(a,new Art.Signal(this),0).getLayoutParams().height=d(138);
            text(empty,"Первая диктовка",20,ink,18);
            hint(empty,"Откройте заметку кнопкой «+», поставьте курсор и нажмите на волну. Здесь можно править и копировать текст.");
            power(empty);
            if(!p.getBoolean("history",true))hint(empty,"Сохранение диктовок выключено.");
        }

        ArrayList<String> ids=new ArrayList<>(map.keySet());ids.sort(Collections.reverseOrder());
        for(String id:ids){
            String s=(String)map.get(id);LinearLayout l=card();
            LinearLayout head=put(l,box(true),0);
            text(head,new java.text.SimpleDateFormat("d MMMM  ·  HH:mm",new Locale("ru")).format(new Date(Long.parseLong(id))),14,muted,0);
            icon(head,4,"Копировать",()->copy(this,s));
            TextView content=text(l,s,18,ink,8);content.setTypeface(Typeface.SANS_SERIF);content.setLineSpacing(d(4),1);
            content.setMaxLines(6);content.setEllipsize(android.text.TextUtils.TruncateAt.END);
            l.setOnClickListener(v->edit(id,s));
            TextView edit=text(l,"Изменить",15,green,8);edit.setGravity(16);edit.setMinHeight(d(40));
        }
    }
    void edit(String id,String s){
        Dialog dialog=new Dialog(this,android.R.style.Theme_Material_Light_NoActionBar);
        Window w=dialog.getWindow();w.setBackgroundDrawable(new ColorDrawable(0x680b1915));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        FrameLayout screen=new FrameLayout(this);
        LinearLayout sheet=box(false);
        screen.addView(sheet,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        screen.setOnApplyWindowInsetsListener((v,in)->{
            int bottom=in.getSystemWindowInsetBottom();
            if(Build.VERSION.SDK_INT>=30)bottom=in.getInsets(WindowInsets.Type.ime()|WindowInsets.Type.systemBars()).bottom;
            screen.setPadding(0,in.getSystemWindowInsetTop(),0,bottom);
            return in;
        });
        sheet.setClickable(true);screen.setOnClickListener(v->dialog.cancel());
        sheet.setBackground(shape(white,d(30)));sheet.setPadding(d(18),d(12),d(18),d(18));
        LinearLayout head=put(sheet,box(true),0);
        text(head,id.isEmpty()?"Новая заметка":"Заметка",22,ink,0);
        icon(head,5,"Закрыть",dialog::cancel);
        head.setOnTouchListener(new View.OnTouchListener(){
            float origin;
            public boolean onTouch(View v,MotionEvent event){
                if(event.getAction()==MotionEvent.ACTION_DOWN){origin=event.getRawY();sheet.animate().cancel();sheet.setAlpha(1);}
                if(event.getAction()==MotionEvent.ACTION_MOVE)sheet.setTranslationY(Math.max(0,event.getRawY()-origin));
                if(event.getAction()==MotionEvent.ACTION_UP || event.getAction()==MotionEvent.ACTION_CANCEL){
                    if(sheet.getTranslationY()>d(82) && event.getAction()==MotionEvent.ACTION_UP)dialog.cancel();
                    sheet.animate().translationY(0).setDuration(160).start();
                }
                return true;
            }
        });
        EditText e=new EditText(this);e.setText(s);e.setSelection(s.length());e.setMinLines(4);e.setMaxLines(8);e.setGravity(48);
        e.setTextSize(18);e.setTextColor(ink);e.setHintTextColor(muted);e.setLineSpacing(d(4),1);
        e.setHint("Начните писать или диктовать…");e.setBackground(null);e.setPadding(0,d(10),0,d(12));
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2,1);sheet.addView(e,params);
        LinearLayout actions=put(sheet,box(true),10);
        if(!id.isEmpty()){
            icon(actions,6,"Удалить",()->{
                AlertDialog ask=new AlertDialog.Builder(this).setMessage("Удалить эту заметку?")
                    .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(v,k)->{notes(this).edit().remove(id).apply();dialog.dismiss();render(true);}).show();
                ask.getWindow().setBackgroundDrawable(shape(white,d(26)));
            });gap(actions);
        }
        Runnable store=()->{
            String value=e.getText().toString();
            if(value.trim().isEmpty()){e.setError("Введите текст");return;}
            save(this,id.isEmpty()?System.currentTimeMillis():Long.parseLong(id),value);
            dialog.dismiss();render(true);
        };
        button(actions,"Сохранить",false,store);gap(actions);
        TextView both=button(actions,"Сохранить и копировать",true,()->{
            store.run();if(!dialog.isShowing())copy(this,e.getText().toString());
        });
        both.setTextSize(14);((LinearLayout.LayoutParams)both.getLayoutParams()).weight=1.65f;
        dialog.setOnCancelListener(v->{
            String value=e.getText().toString();
            if(!value.trim().isEmpty() && !value.equals(s)){
                save(this,id.isEmpty()?System.currentTimeMillis():Long.parseLong(id),value);
                Toast.makeText(this,"Изменения сохранены",0).show();render(true);
            }
        });
        dialog.setContentView(screen);dialog.show();e.requestFocus();
        sheet.setTranslationY(d(72));sheet.setAlpha(0f);sheet.animate().translationY(0).alpha(1).setDuration(210).setInterpolator(new android.view.animation.DecelerateInterpolator(2)).start();
    }
}
