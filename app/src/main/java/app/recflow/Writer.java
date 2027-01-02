package app.recflow;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
import android.view.inputmethod.*;
import android.os.*;
import android.text.InputType;
import static android.view.accessibility.AccessibilityNodeInfo.*;

public class Writer extends AccessibilityService {
    static Writer service;
    final Handler main=new Handler(Looper.getMainLooper());
    final Runnable sync=this::syncButton;
    final Runnable settled=()->{if(!main.hasCallbacks(sync))syncButton();};
    protected void onServiceConnected(){service=this;Home.refresh();syncSoon();}
    public void onDestroy(){
        main.removeCallbacksAndMessages(null);
        if(service==this){
            service=null;
            if(FloatMic.instance!=null)FloatMic.instance.onDestroy();
            Home.refresh();
        }
        super.onDestroy();
    }
    public void onConfigurationChanged(android.content.res.Configuration c){
        super.onConfigurationChanged(c);
        if(FloatMic.instance!=null)FloatMic.instance.onConfigurationChanged(c);
        syncSoon();
    }
    private final Runnable inspect=()->{
        FloatMic m=FloatMic.instance;
        if(m!=null && m.recording && m.target!=null && m.live)m.target.observe();
    };
    void editorSignal(){
        if(FloatMic.instance!=null && FloatMic.instance.recording && !main.hasCallbacks(inspect))main.postDelayed(inspect,48);
    }
    @android.annotation.TargetApi(33)
    @Override public android.accessibilityservice.InputMethod onCreateInputMethod(){
        return new android.accessibilityservice.InputMethod(this){
            @Override public void onStartInput(EditorInfo editor,boolean restarting){
                super.onStartInput(editor,restarting);syncSoon();
            }
            @Override public void onFinishInput(){super.onFinishInput();syncSoon();}
            @Override public void onUpdateSelection(int a,int b,int x,int y,int c,int d){
                editorSignal();
                if(FloatMic.instance==null && !main.hasCallbacks(sync))main.postDelayed(sync,65);
            }
        };
    }
    public void onAccessibilityEvent(AccessibilityEvent e){
        if(service!=this)return;
        if(e.getEventType()==AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED ||
            e.getEventType()==AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED)editorSignal();
        if(!main.hasCallbacks(sync))main.postDelayed(sync,65);
        if(e.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getEventType()==AccessibilityEvent.TYPE_VIEW_FOCUSED){
            main.removeCallbacks(settled);
            main.postDelayed(settled,330);
        }
    }
    void syncSoon(){main.removeCallbacks(sync);main.postDelayed(sync,80);}
    boolean extended(){return Home.prefs(this).getBoolean("extended",true);}
    AccessibilityNodeInfo appRoot(){
        for(AccessibilityWindowInfo w:getWindows()){
            if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION && w.isFocused()){
                AccessibilityNodeInfo r=w.getRoot();
                if(r!=null)return r;
            }
        }
        return getRootInActiveWindow();
    }
    boolean keyboard(){
        for(AccessibilityWindowInfo w:getWindows())
            if(w.getType()==AccessibilityWindowInfo.TYPE_INPUT_METHOD)return true;
        return false;
    }
    // A custom canvas can implement InputConnection while exposing only a plain View.
    EditorInfo activeEditor(){
        if(Build.VERSION.SDK_INT<33 || getInputMethod()==null || !getInputMethod().getCurrentInputStarted()
            || getInputMethod().getCurrentInputConnection()==null)return null;
        EditorInfo info=getInputMethod().getCurrentInputEditorInfo();
        if(info==null || info.packageName==null || password(info.inputType))return null;
        AccessibilityNodeInfo root=appRoot();
        if(root!=null){
            if(root.getPackageName()==null || !info.packageName.contentEquals(root.getPackageName()))return null;
            AccessibilityNodeInfo n=root.findFocus(FOCUS_INPUT);
            if(n!=null && (n.isPassword()||password(n.getInputType())))return null;
        }else if(!keyboard())return null;
        return info.inputType!=0 || keyboard()?info:null;
    }
    boolean editing(){
        try{
            if(getSystemService(android.app.KeyguardManager.class).isKeyguardLocked() ||
                !getSystemService(PowerManager.class).isInteractive())return false;
            if(Build.VERSION.SDK_INT>=33 && getInputMethod()!=null){
                EditorInfo editor=getInputMethod().getCurrentInputEditorInfo();
                if(editor!=null && password(editor.inputType))return false;
            }
            AccessibilityNodeInfo n=focus();
            if(n!=null && n.isVisibleToUser())return true;
            if(!extended())return false;
            if(activeEditor()!=null)return true;
            if(!keyboard())return false;
            AccessibilityNodeInfo root=appRoot();
            if(root==null)return false;
            AccessibilityNodeInfo field=root.findFocus(FOCUS_INPUT);
            return field==null || (!field.isPassword()&&!password(field.getInputType()));
        }catch(Exception ignored){return false;}
    }
    void syncButton(){
        if(service!=this)return;
        FloatMic mic=FloatMic.instance;
        if(mic!=null && mic.recording){
            if(!getSystemService(PowerManager.class).isInteractive() && !mic.stopping)mic.dismiss();
            main.postDelayed(sync,450);return;
        }
        boolean enabled=Home.prefs(this).getBoolean("enabled",true) && Pack.ready(this)
            && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==android.content.pm.PackageManager.PERMISSION_GRANTED;
        if(enabled && extended() && !main.hasCallbacks(settled) && keyboard())
            main.postDelayed(settled,800);
        if(enabled && editing()){
            if(mic==null)new FloatMic(this);
        }else if(mic!=null)mic.dismiss();
    }
    public void onInterrupt(){}
    static boolean password(int type){
        int v=type & InputType.TYPE_MASK_VARIATION;
        return v==128 || v==144 || v==224 || (v==16 && (type&15)==2);
    }
    static boolean allowed(AccessibilityNodeInfo n){
        return n!=null && n.isFocused() && n.isEnabled() && !n.isPassword() && !password(n.getInputType())
            && (n.isEditable() || String.valueOf(n.getClassName()).endsWith("EditText")
                || n.getActionList().contains(AccessibilityAction.ACTION_SET_TEXT)
                || n.getActionList().contains(AccessibilityAction.ACTION_PASTE));
    }
    static AccessibilityNodeInfo focus(){
        if(service==null)return null;
        AccessibilityNodeInfo root=service.getRootInActiveWindow();
        AccessibilityNodeInfo n=root==null?null:root.findFocus(FOCUS_INPUT);
        if(allowed(n))return n;
        n=service.findFocus(FOCUS_INPUT);
        if(allowed(n))return n;
        for(AccessibilityWindowInfo w:service.getWindows()){
            if(w.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION || !(w.isFocused()||w.isActive()))continue;
            root=w.getRoot();
            if(root==null)continue;
            n=root.findFocus(FOCUS_INPUT);
            if(allowed(n))return n;
            if(allowed(root))return root;
        }
        return null;
    }
    static String value(AccessibilityNodeInfo n){
        return n.isShowingHintText() || n.getText()==null ? "" : n.getText().toString();
    }
    // Android 13+: replace only our dictated span through the current editor.
    @android.annotation.TargetApi(33)
    static class Direct {
        EditorInfo editor;
        String left,right,previous="";
        int start,end;
        Direct(AccessibilityNodeInfo n){
            var method=service.getInputMethod();
            if(method==null || !method.getCurrentInputStarted())return;
            EditorInfo info=method.getCurrentInputEditorInfo();
            var conn=method.getCurrentInputConnection();
            if(info==null || info.packageName==null || info.inputType==0 || password(info.inputType) || conn==null)return;
            if(n!=null && !info.packageName.contentEquals(n.getPackageName()))return;
            if(n==null && (!service.extended() || service.activeEditor()!=info))return;
            SurroundingText s=conn.getSurroundingText(96,96,0);
            if(s==null || s.getOffset()<0)return;
            int a=Math.min(s.getSelectionStart(),s.getSelectionEnd()),b=Math.max(s.getSelectionStart(),s.getSelectionEnd());
            String all=s.getText().toString();
            left=all.substring(0,a);right=all.substring(b);
            start=s.getOffset()+a;end=s.getOffset()+b;
            previous=all.substring(a,b);
            editor=info;
        }
        boolean update(String words){
            var method=service.getInputMethod();
            if(method==null || !method.getCurrentInputStarted() || method.getCurrentInputEditorInfo()!=editor)return false;
            var conn=method.getCurrentInputConnection();
            if(conn==null)return false;
            SurroundingText s=conn.getSurroundingText(previous.length()+96,96,0);
            if(s==null || s.getOffset()<0)return false;
            int a=Math.min(s.getSelectionStart(),s.getSelectionEnd())+s.getOffset();
            int b=Math.max(s.getSelectionStart(),s.getSelectionEnd())+s.getOffset();
            String all=s.getText().toString();int from=start-s.getOffset(),to=end-s.getOffset();
            if(b!=end || (a!=start && a!=end) || from<0 || to>all.length()
                || !all.substring(from,to).equals(previous)
                || !all.substring(0,from).endsWith(left) || !all.substring(to).startsWith(right))return false;
            if(words.equals(previous))return true;
            if(a!=start){
                conn.setSelection(start,end);
                SurroundingText selected=conn.getSurroundingText(1,1,0);
                if(selected==null || selected.getOffset()+selected.getSelectionStart()!=start || selected.getOffset()+selected.getSelectionEnd()!=end)return false;
            }
            conn.commitText(words,1,null);
            previous=words;end=start+words.length();
            return true;
        }
        boolean confirmed(){
            var m=service.getInputMethod();
            if(m==null || m.getCurrentInputEditorInfo()!=editor || m.getCurrentInputConnection()==null)return false;
            var s=m.getCurrentInputConnection().getSurroundingText(previous.length()+2,0,0);
            return s!=null && s.getText().toString().endsWith(previous) && s.getOffset()+s.getSelectionEnd()==end;
        }
    }
    static class Target {
        final FloatMic owner;
        EditorInfo initialEditor;
        boolean oneShot;
        Span span=new Span();
        boolean written,edited,selection;
        long settle,ownWrite;
        Target(FloatMic owner){
            this.owner=owner;
            try{
                if(service!=null && service.extended())initialEditor=service.activeEditor();
            }catch(RuntimeException ignored){}
        }
        boolean available(){return span.available();}
        // Inspect current state, not the event payload. Android can deliver our own selection
        // notifications after a later keystroke. Never write from inside a selection callback.
        boolean observe(){
            if(service==null || !available())return false;
            try{
                AccessibilityNodeInfo n=focus();
                if(span.node!=null && (n==null || !n.equals(span.node)))return false;
                int change=span.change(n);
                if(change<0)return false;
                if(change==0&&!selection)return true;
                if(SystemClock.uptimeMillis()-ownWrite<60){
                    service.main.removeCallbacks(service.inspect);
                    service.main.postDelayed(service.inspect,65);
                    return false;
                }
                if(written){
                    owner.seal();
                    written=false;
                }
                edited=true;
                settle=SystemClock.uptimeMillis()+320;
                selection=change==2;
                if(selection)return false;
                Span fresh=new Span();
                if(!fresh.available()||!span.sameEditor(fresh)||fresh.selected())return false;
                span=fresh;selection=false;
                return true;
            }catch(Exception e){return false;}
        }
        boolean update(String words,boolean last,int generation){
            if(service==null)return false;
            try{
                if(last && !written && !edited && !words.isEmpty() && initialEditor!=null &&
                    span.direct==null && (span.before==null || span.opaque) && Build.VERSION.SDK_INT>=33 &&
                    service.activeEditor()==initialEditor){
                    // Opaque rich editor: commit once, never replace the whole document.
                    service.getInputMethod().getCurrentInputConnection().commitText(words,1,null);
                    oneShot=true;
                    return true;
                }
                if(!available() || !observe() || generation!=owner.cut)return false;
                if(SystemClock.uptimeMillis()<settle && !words.isEmpty())return false;
                if(words.isEmpty())return edited;
                String part=words;
                if(edited){
                    String left=span.before!=null?span.before:span.direct==null?"":span.direct.left;
                    String right=span.after!=null?span.after:span.direct==null?"":span.direct.right;
                    if(!left.isEmpty() && (Character.isLetterOrDigit(left.codePointBefore(left.length()))
                        || ".,!?:;…»)]".indexOf(left.charAt(left.length()-1))>=0))part=" "+part;
                    if(!right.isEmpty() && Character.isLetterOrDigit(right.codePointAt(0)))part+=" ";
                }
                boolean ok=span.update(part,last);
                if(ok){written=true;ownWrite=SystemClock.uptimeMillis();}
                return ok;
            }catch(Exception ignored){return false;}
        }
        boolean confirmed(String words){
            return oneShot || edited&&!written&&words.isEmpty() || span.confirmed(words);
        }
    }

    static class Span {
        AccessibilityNodeInfo node;
        Direct direct;
        String before,after,expected;
        boolean opaque;
        int cursor=-1,initialStart,initialEnd;

        Span(){
            if(service==null)return;
            try{
                node=focus();
                if(Build.VERSION.SDK_INT>=33){
                    try{Direct d=new Direct(node);if(d.editor!=null)direct=d;}catch(Exception ignored){}
                }
                if(node==null)return;
                expected=value(node);
                int a=node.getTextSelectionStart(),b=node.getTextSelectionEnd();
                opaque=direct==null && service.extended() && expected.isEmpty() && (a<0||b<0)
                    && !String.valueOf(node.getClassName()).endsWith("EditText");
                if(opaque)return;
                if(expected.isEmpty())a=b=0;
                if(a<0||b<0||Math.max(a,b)>expected.length())return;
                initialStart=a;initialEnd=b;
                before=expected.substring(0,Math.min(a,b));after=expected.substring(Math.max(a,b));
            }catch(Exception e){node=null;}
        }
        boolean sameEditor(Span fresh){
            if(node!=null && fresh.node!=null)return node.equals(fresh.node);
            return direct!=null && fresh.direct!=null && direct.editor==fresh.direct.editor;
        }
        boolean selected(){
            return before!=null?initialStart!=initialEnd:direct!=null&&direct.start!=direct.end;
        }
        // -1 unavailable, 0 unchanged, 1 manual edit or caret move, 2 active selection.
        int change(AccessibilityNodeInfo n){
            if(n!=null && n.equals(node) && n.refresh() && before!=null){
                if(!allowed(n))return -1;
                String now=value(n);
                int a=n.getTextSelectionStart(),b=n.getTextSelectionEnd();
                if(now.isEmpty() && a<0 && b<0)a=b=0;
                if(a>=0 && b>=0 && Math.max(a,b)<=now.length()){
                    if(a!=b && (cursor>=0 || a!=initialStart || b!=initialEnd || !now.equals(expected)))return 2;
                    return now.equals(expected) && (cursor>=0?a==cursor:a==initialStart && b==initialEnd)?0:1;
                }
            }
            if(direct!=null && Build.VERSION.SDK_INT>=33){
                var method=service.getInputMethod();
                if(method==null || method.getCurrentInputEditorInfo()!=direct.editor || method.getCurrentInputConnection()==null)return -1;
                var text=method.getCurrentInputConnection().getSurroundingText(direct.previous.length()+96,96,0);
                if(text==null||text.getOffset()<0)return -1;
                int a=text.getSelectionStart(),b=text.getSelectionEnd();
                if(a!=b && (a+text.getOffset()!=direct.start || b+text.getOffset()!=direct.end))return 2;
                if(b+text.getOffset()!=direct.end)return 1;
                String all=text.getText().toString();
                return all.substring(0,b).endsWith(direct.left+direct.previous) && all.substring(b).startsWith(direct.right)?0:1;
            }
            return n!=null && n.equals(node) && expected.equals(value(n))?0:-1;
        }
        boolean available(){return node!=null || direct!=null;}
        boolean update(String words,boolean last){
            if(!available() || words.isEmpty() || service==null)return false;
            try{
                AccessibilityNodeInfo n=focus();
                if(node!=null && n!=null && !node.equals(n)){return false;}
                if(node!=null && (n==null || change(n)!=0))return false;
                if(direct!=null){
                    if(direct.update(words)){
                        if(studio.t3mer.dictflow.BuildConfig.DEBUG)android.util.Log.d("DFQA","Editor connection");
                        if(before!=null){expected=before+words+after;cursor=before.length()+words.length();}
                        return true;
                    }
                    direct=null;
                }
                if(n==null || !n.equals(node) || !n.refresh())return false;
                String current=value(n);
                if(!allowed(n)||!expected.equals(current))return false;
                if(cursor<0 && before!=null && !current.isEmpty() && (initialStart!=n.getTextSelectionStart() || initialEnd!=n.getTextSelectionEnd())){return false;}
                if(cursor>=0 && n.getTextSelectionEnd()>=0 && (n.getTextSelectionEnd()!=cursor || n.getTextSelectionStart()!=cursor)){return false;}
                if(before!=null){
                    String next=before+words+after;
                    if(next.equals(current))return true;
                    if(n.getMaxTextLength()>=0 && next.length()>n.getMaxTextLength())return false;
                    Bundle b=new Bundle();
                    b.putCharSequence(ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,next);
                    if(n.performAction(ACTION_SET_TEXT,b)){
                        if(studio.t3mer.dictflow.BuildConfig.DEBUG)android.util.Log.d("DFQA","Accessibility action");
                        expected=next;cursor=before.length()+words.length();
                        b.clear();b.putInt(ACTION_ARGUMENT_SELECTION_START_INT,cursor);b.putInt(ACTION_ARGUMENT_SELECTION_END_INT,cursor);
                        n.performAction(ACTION_SET_SELECTION,b);
                        return true;
                    }
                }
                if(!last || cursor>=0 || !Home.prefs(service).getBoolean("copyAfter",true))return false;
                Home.copy(service,words);
                if(n.performAction(ACTION_PASTE))return true;
                for(AccessibilityAction action:n.getActionList()){
                    String label=String.valueOf(action.getLabel());
                    if(("paste".equalsIgnoreCase(label)||"вставить".equalsIgnoreCase(label))&&n.performAction(action.getId()))return true;
                }
            }catch(Exception ignored){}
            return false;
        }
        boolean confirmed(String words){
            try{
                if(service==null)return false;
                if(direct!=null)return direct.confirmed();
                return node!=null && node.refresh() && (cursor<0?value(node).contains(words):expected.equals(value(node)));
            }catch(Exception e){return false;}
        }
    }
}
