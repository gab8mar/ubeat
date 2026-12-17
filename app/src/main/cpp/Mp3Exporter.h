#pragma once

namespace ubeat {

void* openMp3Encoder(const char* outputPath, int sampleRate, int bitrateKbps);
int writeMp3Float(void* handle, const float* left, const float* right, int numFrames);
bool closeMp3Encoder(void* handle);

}  // namespace ubeat
