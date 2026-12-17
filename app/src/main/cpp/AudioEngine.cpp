#include "AudioEngine.h"

#include <algorithm>
#include <cmath>
#include <cstring>

namespace ubeat {

AudioEngine::AudioEngine() = default;

AudioEngine::~AudioEngine() {
    stop();
    sampleStore_.releaseAll();
}

bool AudioEngine::start() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (running_.load(std::memory_order_acquire) && stream_) {
        return true;
    }
    return openAndStartStream();
}

void AudioEngine::stop() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    running_.store(false, std::memory_order_release);
    if (stream_) {
        stream_->stop();
        stream_->close();
        stream_.reset();
    }
    for (auto& voice : voices_) {
        voice.active = false;
    }
    activeVoicesCount_.store(0, std::memory_order_relaxed);
    commandQueue_.clearConsumer();
}

bool AudioEngine::openAndStartStream() {
    oboe::AudioStreamBuilder builder;
    builder.setDirection(oboe::Direction::Output)
        ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
        ->setSharingMode(oboe::SharingMode::Shared)
        ->setFormat(oboe::AudioFormat::Float)
        ->setChannelCount(oboe::ChannelCount::Stereo)
        ->setDataCallback(this)
        ->setErrorCallback(this);

    oboe::Result result = builder.openStream(stream_);
    if (result != oboe::Result::OK || !stream_) {
        stream_.reset();
        return false;
    }

    sampleRate_.store(stream_->getSampleRate(), std::memory_order_release);
    const auto api = stream_->getAudioApi();
    backendApi_.store(
        api == oboe::AudioApi::AAudio ? 1 : (api == oboe::AudioApi::OpenSLES ? 2 : 0),
        std::memory_order_release
    );

    const int32_t framesPerBurst = stream_->getFramesPerBurst();
    if (framesPerBurst > 0) {
        stream_->setBufferSizeInFrames(framesPerBurst * 2);
    }

    result = stream_->requestStart();
    if (result != oboe::Result::OK) {
        stream_->close();
        stream_.reset();
        return false;
    }

    running_.store(true, std::memory_order_release);
    return true;
}

void AudioEngine::setMaxPolyphony(int polyphony) {
    maxPolyphony_.store(std::clamp(polyphony, 16, kMaxPoolVoices), std::memory_order_relaxed);
}

void AudioEngine::loadSample(int sampleId, const float* data, size_t length, int sampleRate, int rootMidi) {
    sampleStore_.setSample(sampleId, data, length, sampleRate, rootMidi);
}

void AudioEngine::noteOn(int sampleId, int midiNote, float velocity, float pan) {
    AudioCommand cmd{
        CommandType::NOTE_ON,
        sampleId,
        midiNote,
        velocity,
        pan
    };
    commandQueue_.push(cmd);
}

void AudioEngine::noteOff(int sampleId, int midiNote) {
    AudioCommand cmd{
        CommandType::NOTE_OFF,
        sampleId,
        midiNote,
        0.0f,
        0.0f
    };
    commandQueue_.push(cmd);
}

void AudioEngine::stopAll() {
    AudioCommand cmd{CommandType::STOP_ALL, 0, 0, 0.0f, 0.0f};
    commandQueue_.push(cmd);
}

int AudioEngine::getSampleRate() const {
    return sampleRate_.load(std::memory_order_acquire);
}

std::string AudioEngine::getBackendName() const {
    switch (backendApi_.load(std::memory_order_acquire)) {
        case 1: return "AAudio";
        case 2: return "OpenSL ES";
        default: return "Oboe";
    }
}

int AudioEngine::getActiveVoicesCount() const {
    return activeVoicesCount_.load(std::memory_order_relaxed);
}

void AudioEngine::handleCommand(const AudioCommand& cmd) {
    switch (cmd.type) {
        case CommandType::NOTE_ON:
            allocateVoice(cmd.sampleId, cmd.midiNote, cmd.velocity, cmd.pan);
            break;
        case CommandType::NOTE_OFF:
            for (auto& voice : voices_) {
                if (voice.active && voice.sampleId == cmd.sampleId && voice.midiNote == cmd.midiNote) {
                    voice.triggerRelease();
                }
            }
            break;
        case CommandType::STOP_ALL:
            for (auto& voice : voices_) {
                voice.triggerRelease();
            }
            break;
        case CommandType::SET_MASTER_GAIN:
            masterGain_.store(std::clamp(cmd.velocity, 0.0f, 1.5f), std::memory_order_relaxed);
            break;
    }
}

void AudioEngine::allocateVoice(int sampleId, int midiNote, float velocity, float pan) {
    const SampleData* sample = sampleStore_.getSample(sampleId);
    if (sample == nullptr) {
        return;
    }

    const int limit = std::clamp(maxPolyphony_.load(std::memory_order_relaxed), 16, kMaxPoolVoices);
    int targetIdx = -1;
    uint64_t oldestOrder = UINT64_MAX;
    int oldestIdx = 0;

    for (int i = 0; i < limit; ++i) {
        if (!voices_[i].active) {
            targetIdx = i;
            break;
        }
        if (voices_[i].startOrder < oldestOrder) {
            oldestOrder = voices_[i].startOrder;
            oldestIdx = i;
        }
    }

    if (targetIdx < 0) {
        targetIdx = oldestIdx;
    }

    voices_[targetIdx].start(
        sample,
        sampleId,
        midiNote,
        velocity,
        pan,
        sampleRate_.load(std::memory_order_relaxed),
        ++voiceCounter_
    );
}

// Real-time audio callback: zero allocations, zero locks, zero I/O.
oboe::DataCallbackResult AudioEngine::onAudioReady(
    oboe::AudioStream* /*audioStream*/,
    void* audioData,
    int32_t numFrames
) {
    auto* out = static_cast<float*>(audioData);
    const size_t totalFloats = static_cast<size_t>(numFrames) * 2;
    std::memset(out, 0, totalFloats * sizeof(float));

    AudioCommand cmd;
    int processed = 0;
    while (processed < 64 && commandQueue_.pop(cmd)) {
        handleCommand(cmd);
        ++processed;
    }

    const int limit = std::clamp(maxPolyphony_.load(std::memory_order_relaxed), 16, kMaxPoolVoices);
    int activeCount = 0;
    for (int i = 0; i < limit; ++i) {
        if (voices_[i].active) {
            voices_[i].render(out, numFrames);
            if (voices_[i].active) {
                ++activeCount;
            }
        }
    }
    activeVoicesCount_.store(activeCount, std::memory_order_relaxed);

    const float gain = masterGain_.load(std::memory_order_relaxed);
    for (size_t i = 0; i < totalFloats; ++i) {
        const float x = out[i] * gain;
        out[i] = x / (1.0f + std::fabs(x));
    }

    return oboe::DataCallbackResult::Continue;
}

void AudioEngine::onErrorAfterClose(oboe::AudioStream* /*oboeStream*/, oboe::Result /*error*/) {
    std::lock_guard<std::mutex> lock(streamMutex_);
    stream_.reset();
    if (running_.load(std::memory_order_acquire)) {
        openAndStartStream();
    }
}

}  // namespace ubeat
