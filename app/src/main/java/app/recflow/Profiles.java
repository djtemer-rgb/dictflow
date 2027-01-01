package app.recflow;

import android.app.*;
import android.widget.*;
import android.view.*;
import android.text.InputType;
import org.json.*;
import java.util.UUID;
import static app.recflow.Home.*;

final class Profiles {
    final Home h;
    final Vault vault;
    Profiles(Home h){this.h=h;vault=new Vault(h);}
    void show(){
        LinearLayout l=h.card();
        h.text(l,"Провайдеры и ключи",19,ink,0);
        h.hint(l,"Живой текст даёт TinyASR. Для уточнения после стопа можно выбрать облачный сервис. Запись уйдёт только выбранному провайдеру.");
        h.button(l,"Только TinyASR"+(vault.active().isEmpty()?"   ✓":""),vault.active().isEmpty(),()->{vault.select("");h.render(true);});
        for(String id:vault.ids()){
            try{
                JSONObject data=vault.get(id);
                boolean used=vault.active().equals(id);
                h.row(l,(used?"✓  ":"")+data.getString("name")+(vault.db.contains(id)?"":"   ·   добавить ключ"),8,()->edit(id,data));
            }catch(Exception e){h.row(l,"Ключ недоступен · удалить",6,()->{vault.remove(id);h.render(true);});}
        }
        h.button(l,"＋  Свой провайдер",false,()->edit(UUID.randomUUID().toString(),new JSONObject()));
        h.hint(l,"Ключи хранятся на устройстве в зашифрованном виде. Поддерживается API формата OpenAI Audio Transcriptions.");
    }
    EditText field(LinearLayout l,String title,String s,boolean secret){
        h.text(l,title,14,muted,12);
        EditText t=h.put(l,new EditText(h),4);t.setTextSize(16);t.setTextColor(ink);
        t.setSingleLine();t.setInputType(InputType.TYPE_CLASS_TEXT|(secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        t.setText(s);t.setMinHeight(h.d(48));t.setPadding(h.d(12),0,h.d(12),0);t.setBackground(shape(mint,h.d(14)));
        t.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);t.setSaveEnabled(false);return t;
    }
    void edit(String id,JSONObject data){
        boolean groq=id.equals("groq"),saved=vault.db.contains(id);
        Dialog dialog=new Dialog(h);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w=dialog.getWindow();w.setBackgroundDrawable(shape(white,h.d(26)));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(h);LinearLayout l=h.box(false);int pad=h.d(20);l.setPadding(pad,pad,pad,pad);scroll.addView(l);
        h.text(l,groq?"Groq":"Свой провайдер",22,ink,0);
        EditText name=groq?null:field(l,"Название",data.optString("name"),false);
        EditText url=groq?null:field(l,"Полный HTTPS-адрес для расшифровки",data.optString("url"),false);
        if(groq)h.row(l,"Получить ключ на console.groq.com",8,()->h.link("https://console.groq.com/keys"));
        EditText model=field(l,"Модель",data.optString("model"),false);
        EditText key=field(l,saved?"Новый API-ключ · необязательно":"API-ключ","",true);
        key.setHint(saved?"Ключ уже сохранён":"Вставьте ключ");
        EditText prompt=field(l,"Подсказка · имена и термины",data.optString("prompt"),false);
        h.hint(l,"При выборе сервиса после стопа ему будет отправлена аудиозапись и подсказка. Возможна плата по тарифу провайдера.");
        h.button(l,"Сохранить и выбрать",true,()->{
            try{
                String label=groq?"Groq":name.getText().toString().trim(),endpoint=groq?Vault.GROQ:url.getText().toString().trim();
                String secret=key.getText().toString().trim(),m=model.getText().toString().trim();
                if(label.isEmpty()){name.setError("Укажите название");return;}
                try{Vault.url(endpoint);}catch(Exception e){if(url!=null)url.setError("Нужен HTTPS-адрес без параметров");return;}
                if(m.isEmpty()){model.setError("Укажите модель");return;}
                if(secret.isEmpty() && endpoint.equals(data.optString("url")))secret=data.optString("key");
                if(secret.isEmpty()||secret.matches(".*\\s.*")){key.setError("Вставьте ключ для этого адреса");return;}
                vault.save(id,new JSONObject().put("name",label).put("url",endpoint).put("model",m).put("key",secret).put("prompt",prompt.getText().toString().trim()));
                vault.select(id);dialog.dismiss();h.render(true);
            }catch(Exception ex){Toast.makeText(h,"Не удалось сохранить ключ",1).show();}
        });
        if(saved)h.button(l,"Удалить ключ и профиль",false,()->{
            AlertDialog a=new AlertDialog.Builder(h).setMessage("Удалить сохранённый ключ с устройства?").setNegativeButton("Отмена",null)
                .setPositiveButton("Удалить",(v,k)->{vault.remove(id);dialog.dismiss();h.render(true);}).show();
            a.getWindow().setBackgroundDrawable(shape(white,h.d(24)));
        });
        h.button(l,"Отмена",false,dialog::dismiss);
        dialog.setContentView(scroll);dialog.show();w.setLayout(h.getResources().getDisplayMetrics().widthPixels-h.d(32),-2);
    }
}
