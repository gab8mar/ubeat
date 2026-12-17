cmake_minimum_required(VERSION 3.22.1)
project(ubeat_audio LANGUAGES C CXX)

find_package(oboe REQUIRED CONFIG)

set(LAME_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/lame)
set(LAME_SOURCES
    ${LAME_DIR}/bitstream.c
    ${LAME_DIR}/encoder.c
    ${LAME_DIR}/fft.c
    ${LAME_DIR}/gain_analysis.c
    ${LAME_DIR}/id3tag.c
    ${LAME_DIR}/lame.c
    ${LAME_DIR}/newmdct.c
    ${LAME_DIR}/presets.c
    ${LAME_DIR}/psymodel.c
    ${LAME_DIR}/quantize.c
    ${LAME_DIR}/quantize_pvt.c
    ${LAME_DIR}/reservoir.c
    ${LAME_DIR}/set_get.c
    ${LAME_DIR}/tables.c
    ${LAME_DIR}/takehiro.c
    ${LAME_DIR}/util.c
    ${LAME_DIR}/vbrquantize.c
    ${LAME_DIR}/VbrTag.c
    ${LAME_DIR}/version.c
)

add_library(mp3lame STATIC ${LAME_SOURCES})
target_include_directories(mp3lame PRIVATE ${LAME_DIR} ${LAME_DIR}/include)
target_compile_definitions(mp3lame PRIVATE HAVE_CONFIG_H STDC_HEADERS)
target_compile_options(
    mp3lame
    PRIVATE
    -O3
    -Wno-deprecated-declarations
    -Wno-tautological-compare
    -Wno-shift-negative-value
)

add_library(
    ubeat_audio
    SHARED
    AudioEngine.cpp
    VoiceDsp.cpp
    Mp3Exporter.cpp
    jni_bridge.cpp
)

target_compile_features(ubeat_audio PRIVATE cxx_std_17)
target_include_directories(ubeat_audio PRIVATE ${LAME_DIR}/include)

target_link_libraries(
    ubeat_audio
    PRIVATE
    mp3lame
    oboe::oboe
    log
    android
)
