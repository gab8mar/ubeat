cmake_minimum_required(VERSION 3.22.1)
project(ubeat_audio LANGUAGES C CXX)

find_package(oboe REQUIRED CONFIG)

add_library(
    ubeat_audio
    SHARED
    AudioEngine.cpp
    VoiceDsp.cpp
    jni_bridge.cpp
)

target_compile_features(ubeat_audio PRIVATE cxx_std_17)

target_link_libraries(
    ubeat_audio
    PRIVATE
    oboe::oboe
    log
    android
)
