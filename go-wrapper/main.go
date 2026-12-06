package main

/*
#include <stdlib.h>
*/
import "C"

import (
    "fmt"
    "os"
    "runtime/debug"

    "golang.org/x/sys/unix"

    "github.com/xjasonlyu/tun2socks/v2/engine"
)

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

func redirectStdio(logPath string) {
    f, err := os.OpenFile(logPath, os.O_APPEND|os.O_CREATE|os.O_WRONLY, 0644)
    if err != nil {
        return
    }
    unix.Dup2(int(f.Fd()), 1)
    unix.Dup2(int(f.Fd()), 2)
}

//export StartTun2Socks
func StartTun2Socks(tunFd C.int, proxyURL *C.char, logPath *C.char) (ret C.int) {
    logP := C.GoString(logPath)
    redirectStdio(logP)
    defer func() {
        if r := recover(); r != nil {
            appendLog(logP, fmt.Sprintf("G: PANIC: %v\n%s", r, debug.Stack()))
            ret = -99
        }
    }()

    device := fmt.Sprintf("fd://%d", int(tunFd))
    proxy := C.GoString(proxyURL)
    appendLog(logP, fmt.Sprintf("G: StartTun2Socks device=%s", device))
    appendLog(logP, fmt.Sprintf("G: proxy=%s", proxy))

    key := &engine.Key{
        Device:   device,
        Proxy:    proxy,
        MTU:      1500,
        LogLevel: "info",
    }

    engine.Insert(key)
    engine.Start()
    appendLog(logP, "G: tun2socks started")
    return 0
}

//export StopTun2Socks
func StopTun2Socks() (ret C.int) {
    defer func() {
        if r := recover(); r != nil {
            ret = -99
        }
    }()
    engine.Stop()
    return 0
}

func main() {}
