#include <jni.h>

extern int StartTun2Socks(int tunFd, char *proxyURL, char *logPath);
extern int StopTun2Socks(void);

JNIEXPORT jint JNICALL
Java_com_he_egress_core_EgressVpnService_StartTun2Socks(
        JNIEnv *env, jobject thiz, jint tunFd, jstring proxyURL, jstring logPath) {
    const char *c1 = (*env)->GetStringUTFChars(env, proxyURL, NULL);
    const char *c2 = (*env)->GetStringUTFChars(env, logPath, NULL);
    int ret = StartTun2Socks((int)tunFd, (char *)c1, (char *)c2);
    if (c1) (*env)->ReleaseStringUTFChars(env, proxyURL, c1);
    if (c2) (*env)->ReleaseStringUTFChars(env, logPath, c2);
    return (jint)ret;
}

JNIEXPORT jint JNICALL
Java_com_he_egress_core_EgressVpnService_StopTun2Socks(
        JNIEnv *env, jobject thiz) {
    return (jint)StopTun2Socks();
}
