cmake_minimum_required(VERSION 3.18.1)
project("egress")

# We will compile the hev-socks5-tunnel source directly
add_subdirectory(hev-socks5-tunnel)

add_library(egress-jni SHARED egress-jni.cpp)

target_link_libraries(egress-jni
        hev-socks5-tunnel
        log)
