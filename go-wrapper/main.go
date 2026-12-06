package main

/*
#include <stdint.h>
#include <stdlib.h>
*/
import "C"

import (
    "context"
    "github.com/sagernet/sing-box"
    "github.com/sagernet/sing-box/option"
    singjson "github.com/sagernet/sing/common/json"
)

var currentBox *box.Box

// platformStub satisfies sing-box's platform interface with no-ops.
// Without it, the library panics when it tries to call methods on a nil platform.
type platformStub struct{}

func (platformStub) UsePlatformAutoDetectInterfaceControl() bool  { return false }
func (platformStub) AutoDetectInterfaceControl(fd int) error      { return nil }
func (platformStub) UsePlatformInterface() bool                   { return false }
func (platformStub) UsePlatformNetworkManager() bool              { return false }
func (platformStub) UsePlatformWIFIState() bool                   { return false }

//export StartBox
func StartBox(configJSON *C.char) C.int {
    if currentBox != nil {
        return -1
    }

    cfgStr := C.GoString(configJSON)

    var options option.Options
    if err := singjson.Unmarshal([]byte(cfgStr), &options); err != nil {
        return -2
    }

    b, err := box.New(box.Options{
        Options:  options,
        Context:  context.Background(),
        Platform: platformStub{},
    })
    if err != nil {
        return -3
    }

    if err := b.Start(); err != nil {
        b.Close()
        return -4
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

func main() {}
