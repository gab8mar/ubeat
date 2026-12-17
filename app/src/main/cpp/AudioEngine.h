#pragma once

#include <array>
#include <atomic>
#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <oboe/Oboe.h>
#include "LockFreeQueue.h"
#include "SampleStore.h"
#include "Voice.h"

namespace ubeat {

class AudioEngine : public oboe::AudioStreamDataCallback,
                    public oboe::AudioStreamErrorCallback {
public:
    static constexpr int kMaxPoolVoices = 64;

    AudioEngine();
    ~AudioEngine() override;

    bool start();
    void stop();

    void setMaxPolyphony(int polyphony);
    void loadSample(int sampleId, const float* data, size_t length, int sampleRate, int rootMidi);
    void noteOn(int sampleId, int midiNote, float velocity, float pan);
    void noteOff(int sampleId, int midiNote);
    void stopAll();

    int getSampleRate() const;
    std::string getBackendName() const;
    int getActiveVoicesCount() const;

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames
    ) override;

    void onErrorAfterClose(oboe::AudioStream* oboeStream, oboe::Result error) override;

private:
    bool openAndStartStream();
    void handleCommand(const AudioCommand& cmd);
    void allocateVoice(int sampleId, int midiNote, float velocity, float pan);

    std::mutex streamMutex_{};
    std::shared_ptr<oboe::AudioStream> stream_{};
    std::atomic<bool> running_{false};
    std::atomic<int> sampleRate_{44100};
    std::atomic<int> maxPolyphony_{32};
    std::atomic<float> masterGain_{0.9f};
    std::atomic<int> activeVoicesCount_{0};
    std::atomic<int> backendApi_{0};  // 0 = unknown, 1 = AAudio, 2 = OpenSL ES

    SampleStore sampleStore_{};
    LockFreeQueue<AudioCommand, 256> commandQueue_{};
    std::array<Voice, kMaxPoolVoices> voices_{};
    uint64_t voiceCounter_{0};
};

}  // namespace ubeat
