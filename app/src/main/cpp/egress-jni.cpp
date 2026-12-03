#include <jni.h>
#include <string>
#include <android/log.h>

#define LOG_TAG "EgressJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Forward declaration of the hev-socks5-tunnel main function
extern "C" int hev_socks5_tunnel_main_from_file(const char *config_path, int tun_fd);

extern "C" JNIEXPORT jint JNICALL
Java_com_he_egress_core_EgressVpnService_startTunnel(
        JNIEnv* env,
        jobject /* this */,
        jint tun_fd,
        jstring config_path) {
    
    const char *nativeString = env->GetStringUTFChars(config_path, 0);
    LOGI("Starting tunnel with config: %s, tun_fd: %d", nativeString, tun_fd);
    
    // This function blocks until the tunnel stops
    int ret = hev_socks5_tunnel_main_from_file(nativeString, tun_fd);
    
    env->ReleaseStringUTFChars(config_path, nativeString);
    LOGI("Tunnel stopped with code: %d", ret);
    return ret;
}
