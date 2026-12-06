#include <jni.h>

extern int StartBox(char *configJSON, char *logPath);
extern int StopBox(void);

JNIEXPORT jint JNICALL
Java_com_he_egress_core_EgressVpnService_StartBox(
        JNIEnv *env, jobject thiz, jstring configJSON, jstring logPath) {
    const char *c1 = (*env)->GetStringUTFChars(env, configJSON, NULL);
    const char *c2 = (*env)->GetStringUTFChars(env, logPath, NULL);
    int ret = StartBox((char *)c1, (char *)c2);
    if (c1) (*env)->ReleaseStringUTFChars(env, configJSON, c1);
    if (c2) (*env)->ReleaseStringUTFChars(env, logPath, c2);
    return (jint)ret;
}

JNIEXPORT jint JNICALL
Java_com_he_egress_core_EgressVpnService_StopBox(JNIEnv *env, jobject thiz) {
    return (jint)StopBox();
}
