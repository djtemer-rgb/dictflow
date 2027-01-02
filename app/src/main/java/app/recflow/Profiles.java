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
        h.text(l,Ui.t("Провайдеры и ключи","Providers and keys"),19,ink,0);
        h.hint(l,Ui.t("Живой текст даёт TinyASR. Для уточнения после стопа можно выбрать облачный сервис. Запись уйдёт только выбранному провайдеру.","TinyASR provides live text. For refinement after you stop, choose a cloud service. Only that provider receives the recording."));
        h.button(l,Ui.t("Только TinyASR","TinyASR only")+(vault.active().isEmpty()?"   ✓":""),vault.active().isEmpty(),()->{vault.select("");h.render(true);});
        for(String id:vault.ids()){
            try{
                JSONObject data=vault.get(id);
                boolean used=vault.active().equals(id);
                h.row(l,(used?"✓  ":"")+data.getString("name")+(vault.db.contains(id)?"":Ui.t("   ·   добавить ключ","   ·   add key")),8,()->edit(id,data));
            }catch(Exception e){h.row(l,Ui.t("Ключ недоступен · удалить","Key unavailable · remove"),6,()->{vault.remove(id);h.render(true);});}
        }
        h.button(l,Ui.t("＋  Свой провайдер","＋  Custom provider"),false,()->edit(UUID.randomUUID().toString(),new JSONObject()));
        h.hint(l,Ui.t("Ключи хранятся на устройстве в зашифрованном виде. Поддерживается API формата OpenAI Audio Transcriptions.","Keys are encrypted on this device. Supports the OpenAI Audio Transcriptions API format."));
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
        h.text(l,groq?"Groq":Ui.t("Свой провайдер","Custom provider"),22,ink,0);
        EditText name=groq?null:field(l,Ui.t("Название","Name"),data.optString("name"),false);
        EditText url=groq?null:field(l,Ui.t("Полный HTTPS-адрес для расшифровки","Full HTTPS transcription URL"),data.optString("url"),false);
        if(groq)h.row(l,Ui.t("Получить ключ на console.groq.com","Get a key at console.groq.com"),8,()->h.link("https://console.groq.com/keys"));
        EditText model=field(l,Ui.t("Модель","Model"),data.optString("model"),false);
        EditText key=field(l,saved?Ui.t("Новый API-ключ · необязательно","New API key · optional"):Ui.t("API-ключ","API key"),"",true);
        key.setHint(saved?Ui.t("Ключ уже сохранён","Key already saved"):Ui.t("Вставьте ключ","Paste your key"));
        EditText prompt=field(l,Ui.t("Подсказка · имена и термины","Prompt · names and terms"),data.optString("prompt"),false);
        h.hint(l,Ui.t("При выборе сервиса после стопа ему будет отправлена аудиозапись и подсказка. Возможна плата по тарифу провайдера.","After you stop, the selected service receives the recording and prompt. Provider fees may apply."));
        h.button(l,Ui.t("Сохранить и выбрать","Save and select"),true,()->{
            try{
                String label=groq?"Groq":name.getText().toString().trim(),endpoint=groq?Vault.GROQ:url.getText().toString().trim();
                String secret=key.getText().toString().trim(),m=model.getText().toString().trim();
                if(label.isEmpty()){name.setError(Ui.t("Укажите название","Enter a name"));return;}
                try{Vault.url(endpoint);}catch(Exception e){if(url!=null)url.setError(Ui.t("Нужен HTTPS-адрес без параметров","Enter an HTTPS URL without query parameters"));return;}
                if(m.isEmpty()){model.setError(Ui.t("Укажите модель","Enter a model name"));return;}
                if(secret.isEmpty() && endpoint.equals(data.optString("url")))secret=data.optString("key");
                if(secret.isEmpty()||secret.matches(".*\\s.*")){key.setError(Ui.t("Вставьте ключ для этого адреса","Paste the key for this endpoint"));return;}
                vault.save(id,new JSONObject().put("name",label).put("url",endpoint).put("model",m).put("key",secret).put("prompt",prompt.getText().toString().trim()));
                vault.select(id);dialog.dismiss();h.render(true);
            }catch(Exception ex){Toast.makeText(h,Ui.t("Не удалось сохранить ключ","Could not save key"),Toast.LENGTH_LONG).show();}
        });
        if(saved)h.button(l,Ui.t("Удалить ключ и профиль","Delete key and profile"),false,()->{
            AlertDialog a=new AlertDialog.Builder(h).setMessage(Ui.t("Удалить сохранённый ключ с устройства?","Remove the saved key from this device?")).setNegativeButton(Ui.t("Отмена","Cancel"),null)
                .setPositiveButton(Ui.t("Удалить","Delete"),(v,k)->{vault.remove(id);dialog.dismiss();h.render(true);}).show();
            a.getWindow().setBackgroundDrawable(shape(white,h.d(24)));
        });
        h.button(l,Ui.t("Отмена","Cancel"),false,dialog::dismiss);
        dialog.setContentView(scroll);dialog.show();w.setLayout(h.getResources().getDisplayMetrics().widthPixels-h.d(32),-2);
    }
}
