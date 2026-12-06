package main

/*
#include <stdint.h>
#include <stdlib.h>
*/
import "C"

import (
    "context"
    "unsafe"

    "github.com/sagernet/sing-box"
    "github.com/sagernet/sing-box/option"
    singjson "github.com/sagernet/sing/common/json"
)

var currentBox *box.Box

//export StartBox
func StartBox(configJSON *C.char) C.int {
    if currentBox != nil {
        return -1 // already running
    }

    cfgStr := C.GoString(configJSON)

    var options option.Options
    if err := singjson.Unmarshal([]byte(cfgStr), &options); err != nil {
        return -2 // config parse error
    }

    b, err := box.New(box.Options{
        Options: options,
        Context: context.Background(),
    })
    if err != nil {
        return -3 // box create error
    }

    if err := b.Start(); err != nil {
        b.Close()
        return -4 // start error
    }

    currentBox = b
    return 0
}

//export StopBox
func StopBox() C.int {
    if currentBox != nil {
        currentBox.Close()
        currentBox = nil
    }
    return 0
}

//export IsBoxRunning
func IsBoxRunning() C.int {
    if currentBox != nil {
        return 1
    }
    return 0
}

// silence unused import warning
var _ = unsafe.Pointer(nil)

func main() {}
