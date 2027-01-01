package app.recflow;

import android.content.Context;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** One owner thread. Reuse weights across windows, reset decoder at checkpoint boundaries. */
final class TinyAsr implements AutoCloseable {
    private static native long load(String path, String language) throws IOException;
    private static native void begin(long handle, boolean live) throws IOException;
    private static native byte[] push(long handle, float[] samples);
    private static native byte[] next(long handle);
    private static native void free(long handle);
    private static native void detector(long h,byte[] model,byte[] vad) throws IOException;
    private static native float detect(long h,float[] pcm);
    private static native void english(long h,boolean en);
    void enableAuto(java.io.File directory)throws IOException{
        detector(handle,java.nio.file.Files.readAllBytes(new java.io.File(directory,"tinylid.bin").toPath()),
                 java.nio.file.Files.readAllBytes(new java.io.File(directory,"silero_vad.onnx").toPath()));
    }
    float identify(float[] samples){return detect(handle,samples);}
    void choose(boolean en){english(handle,en);}
    private long handle;
    private final StringBuilder committed = new StringBuilder();
    private String partial = "";


    TinyAsr(java.io.File directory, String language) throws IOException {
        open(directory,language);
    }

    private void open(java.io.File directory,String language) throws IOException {
        try {
            System.loadLibrary("recflow_tiny");
            handle = load(directory.getAbsolutePath(),language);
        } catch (LinkageError e) {
            throw new IOException(Ui.t("Не удалось открыть библиотеку TinyASR","Could not load the TinyASR library"), e);
        }
    }

    private static void append(StringBuilder out, JSONArray words) throws JSONException {
        for (int i=0; i<words.length(); i++) {
            JSONObject word = words.getJSONObject(i);
            if (out.length()>0 && !word.optBoolean("join") && out.charAt(out.length()-1)!='\n') out.append(' ');
            out.append(word.getString("text"));
        }
    }

    String file(float[] pcm) throws Exception {
        begin(handle, false);
        push(handle, pcm);
        push(handle, null);
        StringBuilder text = new StringBuilder();
        byte[] piece;
        while ((piece=next(handle))!=null) {
            append(text, new JSONArray(new String(piece, StandardCharsets.UTF_8)));
        }
        return text.toString().trim();
    }

    void startLive() throws IOException {
        begin(handle, true);
        committed.setLength(0);
        partial = "";
    }

    String live(float[] pcm, boolean finish) throws Exception {
        if (pcm.length>0) events(push(handle, pcm));
        if (finish) events(push(handle, null));
        return (committed+" "+partial).trim();
    }

    private void events(byte[] bytes) throws Exception {
        if (bytes==null) throw new IOException(Ui.t("TinyASR не вернул результат","TinyASR returned no result"));
        JSONArray events = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        for (int i=0; i<events.length(); i++) {
            JSONObject event = events.getJSONObject(i);
            switch (event.getString("type")) {
                case "replace":
                    committed.setLength(0);
                    // Full-context paragraphing replaces all prior commits.
                case "commit":
                    append(committed, event.getJSONArray("words"));
                    partial = "";
                    break;
                case "partial":
                    StringBuilder hypothesis = new StringBuilder();
                    append(hypothesis, event.getJSONArray("open"));
                    append(hypothesis, event.getJSONArray("tail"));
                    partial = hypothesis.toString();
                    break;
            }
        }
    }

    @Override public void close() {
        free(handle);
        handle = 0;
    }
}
