#pragma once

#include <array>
#include <atomic>
#include <memory>
#include <mutex>
#include <vector>

namespace ubeat {

struct SampleData {
    std::vector<float> pcm;
    int sampleRate = 44100;
    int rootMidi = 60;
};

class SampleStore {
public:
    static constexpr int kMaxSamples = 64;

    SampleStore() {
        for (auto& slot : slots_) {
            slot.store(nullptr, std::memory_order_relaxed);
        }
    }

    ~SampleStore() {
        releaseAll();
    }

    void setSample(int sampleId, const float* data, size_t length, int sampleRate, int rootMidi) {
        if (sampleId < 0 || sampleId >= kMaxSamples || data == nullptr || length == 0) {
            return;
        }
        auto nextSample = std::make_unique<SampleData>();
        nextSample->pcm.assign(data, data + length);
        nextSample->sampleRate = sampleRate > 0 ? sampleRate : 44100;
        nextSample->rootMidi = rootMidi;

        std::lock_guard<std::mutex> lock(controlMutex_);
        const SampleData* raw = nextSample.get();
        owned_.push_back(std::move(nextSample));
        slots_[sampleId].store(raw, std::memory_order_release);
    }

    // Lock-free and zero-alloc read for audio thread.
    const SampleData* getSample(int sampleId) const {
        if (sampleId < 0 || sampleId >= kMaxSamples) {
            return nullptr;
        }
        return slots_[sampleId].load(std::memory_order_acquire);
    }

    // Call only when audio stream is stopped.
    void releaseAll() {
        std::lock_guard<std::mutex> lock(controlMutex_);
        for (auto& slot : slots_) {
            slot.store(nullptr, std::memory_order_release);
        }
        owned_.clear();
    }

private:
    std::array<std::atomic<const SampleData*>, kMaxSamples> slots_{};
    std::vector<std::unique_ptr<SampleData>> owned_{};
    std::mutex controlMutex_{};
};

}  // namespace ubeat
