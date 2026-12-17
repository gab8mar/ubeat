#pragma once

#include <array>
#include <atomic>
#include <cstddef>
#include <mutex>

namespace ubeat {

enum class CommandType : int {
    NOTE_ON = 0,
    NOTE_OFF = 1,
    STOP_ALL = 2,
    SET_MASTER_GAIN = 3
};

struct AudioCommand {
    CommandType type = CommandType::NOTE_ON;
    int sampleId = 0;
    int midiNote = 60;
    float velocity = 1.0f;
    float pan = 0.0f;
};

template <typename T, size_t Capacity = 256>
class LockFreeQueue {
    static_assert((Capacity & (Capacity - 1)) == 0, "Capacity must be power of two");

public:
    bool push(const T& item) {
        std::lock_guard<std::mutex> lock(producerMutex_);
        const size_t head = head_.load(std::memory_order_relaxed);
        const size_t next = (head + 1) & kMask;
        if (next == tail_.load(std::memory_order_acquire)) {
            return false;
        }
        buffer_[head] = item;
        head_.store(next, std::memory_order_release);
        return true;
    }

    // Wait-free, lock-free single-consumer pop (safe inside onAudioReady).
    bool pop(T& out) {
        const size_t tail = tail_.load(std::memory_order_relaxed);
        if (tail == head_.load(std::memory_order_acquire)) {
            return false;
        }
        out = buffer_[tail];
        tail_.store((tail + 1) & kMask, std::memory_order_release);
        return true;
    }

    void clearConsumer() {
        tail_.store(head_.load(std::memory_order_acquire), std::memory_order_release);
    }

private:
    static constexpr size_t kMask = Capacity - 1;
    std::array<T, Capacity> buffer_{};
    std::atomic<size_t> head_{0};
    std::atomic<size_t> tail_{0};
    std::mutex producerMutex_{};
};

}  // namespace ubeat
