#include <stdio.h>
#include <jni.h>
#include <string.h>
#include <stdlib.h>
#include <android/log.h>
#include "tinyasr.h"
#include "tinylid.h"

#define API(name) JNIEXPORT JNICALL Java_app_recflow_TinyAsr_##name
typedef struct { TinylidModel *lid; char lang[12]; tinyasr_models *models; tinyasr_session *live; tinyasr_file *file; } Engine;

static void destroy(Engine *e) {
    if (!e) return;
    tinyasr_session_free(e->live);
    tinyasr_file_free(e->file);
    tinyasr_free(e->models);
    if(e->lid)tinylid_free(e->lid);
    free(e);
}

static void error(JNIEnv *env, const char *reason) {
    if (!(*env)->ExceptionCheck(env))
        (*env)->ThrowNew(env, (*env)->FindClass(env,"java/io/IOException"),reason);
}

jlong API(load)(JNIEnv *env,jclass cls,jstring dir,jstring language) {
    char model[1024],vad[1024],para[1024],msg[512]={0};
    const char *path=(*env)->GetStringUTFChars(env,dir,NULL);
    if (!path) return 0;
    snprintf(model,sizeof model,"%s/en-ru-uk.tzf",path);
    snprintf(vad,sizeof vad,"%s/silero_vad.onnx",path);
    snprintf(para,sizeof para,"%s/tinypar.tpar",path);
    (*env)->ReleaseStringUTFChars(env,dir,path);
    Engine *e=calloc(1,sizeof *e);
    if (!e) { error(env,"TinyASR: allocation"); return 0; }
    const char *code=(*env)->GetStringUTFChars(env,language,NULL);
    if (!code) { free(e); return 0; }
    snprintf(e->lang,sizeof e->lang,"%s",code);
    (*env)->ReleaseStringUTFChars(env,language,code);
    e->models=tinyasr_load_file(model,vad,msg,sizeof msg);
    if (!e->models || !tinyasr_set_para_file(e->models,para,msg,sizeof msg)) {
        destroy(e); error(env,msg); return 0;
    }
    return (jlong)e;
}

void API(detector)(JNIEnv *env,jclass cls,jlong handle,jbyteArray model,jbyteArray vad){
    Engine *e=(Engine*)handle;
    jbyte *buf=(*env)->GetByteArrayElements(env,model,NULL);
    if(!buf)return;
    e->lid=tinylid_load((uint8_t*)buf,(*env)->GetArrayLength(env,model));
    (*env)->ReleaseByteArrayElements(env,model,buf,JNI_ABORT);
    if(!e->lid){error(env,"TinyLID");return;}
    buf=(*env)->GetByteArrayElements(env,vad,NULL);
    if(!buf)return;
    int rc=tinylid_set_vad(e->lid,(uint8_t*)buf,(*env)->GetArrayLength(env,vad));
    (*env)->ReleaseByteArrayElements(env,vad,buf,JNI_ABORT);
    if(rc)error(env,"TinyLID VAD");
}
jfloat API(detect)(JNIEnv *env,jclass cls,jlong handle,jfloatArray samples){
    Engine *e=(Engine*)handle;
    if(!e->lid)return 0;
    jfloat *p=(*env)->GetFloatArrayElements(env,samples,NULL);
    if(!p)return 0;
    char lang[32]={0};float score=0;
    int rc=tinylid_detect(e->lid,p,(*env)->GetArrayLength(env,samples),"ru,en",lang,sizeof lang,&score);
    (*env)->ReleaseFloatArrayElements(env,samples,p,JNI_ABORT);
    if(rc!=1)return 0;
    return strcmp(lang,"en")==0?score:-score;
}
void API(english)(JNIEnv *env,jclass cls,jlong handle,jboolean en){
    Engine *e=(Engine*)handle;
    strcpy(e->lang,en?"en":"ru");
}

void API(begin)(JNIEnv *env,jclass cls,jlong handle,jboolean live) {
    Engine *e=(Engine*)handle;
    char msg[512]={0};
    tinyasr_session_free(e->live); e->live=NULL;
    tinyasr_file_free(e->file); e->file=NULL;
    if (live) e->live=tinyasr_session_new(e->models,e->lang,NULL,4,0,msg,sizeof msg);
    else e->file=tinyasr_file_new(e->models,e->lang,4,msg,sizeof msg);
    if (!e->live && !e->file) error(env,msg);
    else __android_log_print(ANDROID_LOG_INFO,"RecTinyASR","c2e03f2 INT4 %s %s",e->lang,live?"stream":"file");
}

static jbyteArray json(JNIEnv *env,const char *s) {
    if (!s) return NULL;
    jsize n=strlen(s);
    jbyteArray a=(*env)->NewByteArray(env,n);
    if (a) (*env)->SetByteArrayRegion(env,a,0,n,(const jbyte*)s);
    return a;
}

jbyteArray API(push)(JNIEnv *env,jclass cls,jlong handle,jfloatArray samples) {
    Engine *e=(Engine*)handle;
    const char *result=NULL;
    if (samples) {
        jsize n=(*env)->GetArrayLength(env,samples);
        jfloat *p=(*env)->GetFloatArrayElements(env,samples,NULL);
        if (!p) return NULL;
        if (e->live) result=tinyasr_session_push(e->live,p,n);
        else tinyasr_file_push(e->file,p,n);
        (*env)->ReleaseFloatArrayElements(env,samples,p,JNI_ABORT);
    } else if (e->live) result=tinyasr_session_finish(e->live);
    else tinyasr_file_finish(e->file);
    return json(env,result);
}
jbyteArray API(next)(JNIEnv *env,jclass cls,jlong handle) {
    return json(env,tinyasr_file_next(((Engine*)handle)->file));
}
void API(free)(JNIEnv *env,jclass cls,jlong handle) { destroy((Engine*)handle); }
