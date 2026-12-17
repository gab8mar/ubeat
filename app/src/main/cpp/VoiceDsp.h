#pragma once

#include <cstddef>
#include <vector>

namespace ubeat {

enum class VocalPresetId : int {
    NONE = 0,
    REVERB = 1,
    ECHO_DELAY = 2,
    AUTOTUNE_PITCH = 3,
    DEEP_VOICE = 4,
    CHIPMUNK = 5,
    ROBOT_RADIO = 6
};

// Processes recorded vocal PCM on a non-realtime worker thread.
std::vector<float> processVoiceBuffer(
    const float* input,
    size_t length,
    int sampleRate,
    int presetId,
    float bpm
);

}  // namespace ubeat
