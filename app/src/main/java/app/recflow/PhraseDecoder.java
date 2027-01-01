package app.recflow;

import java.util.Arrays;
import studio.t3mer.dictflow.BuildConfig;

/** Runs only on the decoder thread. Audio indices are absolute within this recording. */
final class PhraseDecoder {
    final TinyAsr engine;
    final float[] audio;
    final boolean auto,second;
    int start,read,active,quiet,attempt;
    boolean en;
    String prefix="",current="",history="";
    PhraseDecoder(TinyAsr engine,float[] audio,boolean auto,boolean second)throws Exception{
        this.engine=engine;this.audio=audio;this.auto=auto;this.second=second;
        reset(0);
    }
    static String join(String first,String next){
        return first.isEmpty()?next:next.isEmpty()?first:first+" "+next;
    }
    void reset(int at)throws Exception{
        read=start=at;active=quiet=attempt=0;current="";
        if(auto)engine.choose(en);
        engine.startLive();
    }
    // A user edit seals all previously dictated words. No old PCM enters the new editor span.
    void edit(int at)throws Exception{
        // The first words may still be awaiting language ID when the caret moves.
        // Carry that undecoded audio into the new span instead of dropping it.
        boolean pending=auto && attempt==0;
        history=join(history,pending?prefix:text());prefix="";
        reset(pending?Math.min(at,start):at);
    }
    String text(){return auto && attempt==0 ? prefix : join(prefix,current);}
    String transcript(){return join(history,text());}
    void choose(boolean last)throws Exception{
        if(!auto || active<4800 || (!last && active<(attempt==0?16000:40000)) || attempt>=2)return;
        if(last && attempt>0 && active<24000)return;
        float score=engine.identify(Arrays.copyOfRange(audio,Math.max(start,read-80000),read));
        attempt++;
        if(BuildConfig.DEBUG)android.util.Log.d("DFQA","TinyLID score "+score);
        if(score==0 || (score>0)==en)return;
        en=score>0;engine.choose(en);
        engine.startLive();current=engine.live(Arrays.copyOfRange(audio,start,read),false);
    }
    void accept(int until)throws Exception{
        if(auto){
            for(int i=read;i<until;i+=320){
                int end=Math.min(i+320,until);double energy=0;
                for(int j=i;j<end;j++)energy+=audio[j]*audio[j];
                if(energy>(end-i)*0.000034){active+=end-i;quiet=0;}else quiet+=end-i;
                if(quiet>=8000 && active>=3200){until=end;break;}
            }
        }
        String next=engine.live(Arrays.copyOfRange(audio,read,until),false);
        if(!next.isEmpty())current=next;
        read=until;
        if(auto && active>=3200 && quiet>=8000){finishPhrase();reset(read);}
        else choose(false);
    }
    void finishPhrase()throws Exception{
        choose(true);
        String end=engine.live(new float[0],true);
        if(!end.isEmpty())current=end;
        if(second && read-start>=4800 && (!auto || active>=3200)){
            String refined=engine.file(Arrays.copyOfRange(audio,start,read));
            if(!refined.isEmpty())current=refined;
        }
        prefix=join(prefix,current);current="";
    }
}
