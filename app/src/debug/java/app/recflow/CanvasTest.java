package app.recflow;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import android.view.inputmethod.*;

public class CanvasTest extends Activity {
    protected void onCreate(Bundle b){
        super.onCreate(b);
        boolean opaque=getIntent().getBooleanExtra("opaque",false);
        LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(35,150,35,0);
        EditText field=new EditText(this){
            public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo n){
                super.onInitializeAccessibilityNodeInfo(n);
                n.setEditable(false);n.setClassName("test.Canvas");n.setText(null);
                n.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_TEXT);
                n.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_PASTE);
            }
            public InputConnection onCreateInputConnection(EditorInfo e){
                InputConnection base=super.onCreateInputConnection(e);
                if(!opaque || base==null)return base;
                return new InputConnectionWrapper(base,false){
                    public SurroundingText getSurroundingText(int a,int b,int flags){return null;}
                };
            }
        };
        field.setHint("Canvas editor");l.addView(field);
        if(getIntent().getBooleanExtra("password",false))field.setInputType(129);
        Button verify=new Button(this);verify.setText("Check test clipboard");l.addView(verify);
        ClipboardManager cb=getSystemService(ClipboardManager.class);
        verify.setOnClickListener(v->{
            ClipData clip=cb.getPrimaryClip();
            String text=clip==null?"":String.valueOf(clip.getItemAt(0).getText());
            verify.setText(text.equals("df-marker")?"Unchanged":text.equals(field.getText().toString())?"Matches field":text.startsWith("Сегодня")?"Transcript":"Other");
        });
        setContentView(l);
        field.requestFocus();
        field.postDelayed(()->{cb.setPrimaryClip(ClipData.newPlainText("test","df-marker"));getSystemService(InputMethodManager.class).showSoftInput(field,0);},400);
    }
}
