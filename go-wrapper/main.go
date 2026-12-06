package main

/*
#include <stdlib.h>
#include <jni.h>

extern int StartBox(char *configJSON, char *logPath);
extern int StopBox(void);

JNIEXPORT jint JNICALL
Java_com_he_egress_core_EgressVpnService_StartBox(JNIEnv *env, jobject thiz, jstring configJSON, jstring logPath) {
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
*/
import "C"

import (
    "context"
    "encoding/json"
    "fmt"
    "os"
    "runtime/debug"

    "github.com/sagernet/sing-box"
    "github.com/sagernet/sing-box/option"
)

var currentBox *box.Box

func appendLog(path, msg string) {
    if path == "" {
        return
    }
    f, err := os.OpenFile(path, os.O_APPEND|os.O_CREATE|os.O_WRONLY, 0644)
    if err != nil {
        return
    }
    defer f.Close()
    f.WriteString(msg + "\n")
}

//export StartBox
func StartBox(configJSON *C.char, logPath *C.char) (ret C.int) {
    logP := C.GoString(logPath)
    defer func() {
        if r := recover(); r != nil {
            appendLog(logP, fmt.Sprintf("G: PANIC: %v\n%s", r, debug.Stack()))
            ret = -99
        }
    }()

    appendLog(logP, "G: StartBox invoked")

    if currentBox != nil {
        appendLog(logP, "G: already running")
        return -1
    }

    cfgStr := C.GoString(configJSON)
    appendLog(logP, fmt.Sprintf("G: config bytes=%d", len(cfgStr)))

    var opts option.Options
    if err := json.Unmarshal([]byte(cfgStr), &opts); err != nil {
        appendLog(logP, "G: parse error: "+err.Error())
        return -2
    }

    b, err := box.New(box.Options{
        Options: opts,
        Context: context.Background(),
    })
    if err != nil {
        appendLog(logP, "G: box.New error: "+err.Error())
        return -3
    }

    if err := b.Start(); err != nil {
        b.Close()
        appendLog(logP, "G: start error: "+err.Error())
        return -4
    }

    currentBox = b
    appendLog(logP, "G: started OK")
    return 0
}

//export StopBox
func StopBox() (ret C.int) {
    defer func() {
        if r := recover(); r != nil {
            ret = -99
        }
    }()
    if currentBox != nil {
        currentBox.Close()
        currentBox = nil
    }
    return 0
}

func main() {}
