#pragma once

#include <algorithm>
#include <cmath>
#include <cstdint>
#include "SampleStore.h"

namespace ubeat {

struct Voice {
    bool active = false;
    bool releasing = false;
    int sampleId = -1;
    int midiNote = 60;
    const SampleData* sample = nullptr;
    double phase = 0.0;
    double phaseIncrement = 1.0;
    float gainL = 0.0f;
    float gainR = 0.0f;
    float env = 0.0f;
    float attackStep = 0.01f;
    float releaseStep = 0.0015f;
    uint64_t startOrder = 0;

    void start(
        const SampleData* sampleData,
        int id,
        int note,
        float velocity,
        float pan,
        int engineSampleRate,
        uint64_t order
    ) {
        if (sampleData == nullptr || sampleData->pcm.size() < 2) {
            active = false;
            return;
        }
        sample = sampleData;
        sampleId = id;
        midiNote = note;
        phase = 0.0;
        const double pitchRatio = std::pow(2.0, static_cast<double>(note - sampleData->rootMidi) / 12.0);
        const double rateRatio = static_cast<double>(sampleData->sampleRate) /
                                 static_cast<double>(std::max(8000, engineSampleRate));
        phaseIncrement = pitchRatio * rateRatio;

        const float clampedVel = std::clamp(velocity, 0.0f, 1.0f);
        const float clampedPan = std::clamp(pan, -1.0f, 1.0f);
        const float angle = (clampedPan + 1.0f) * 0.25f * 3.14159265f;
        gainL = clampedVel * std::cos(angle) * 0.9f;
        gainR = clampedVel * std::sin(angle) * 0.9f;

        const float safeRate = static_cast<float>(std::max(8000, engineSampleRate));
        attackStep = 1.0f / std::max(1.0f, safeRate * 0.002f);   // ~2 ms anti-click
        releaseStep = 1.0f / std::max(1.0f, safeRate * 0.018f); // ~18 ms release

        env = 0.0f;
        releasing = false;
        active = true;
        startOrder = order;
    }

    void triggerRelease() {
        if (active) {
            releasing = true;
        }
    }

    void render(float* outInterleaved, int32_t numFrames) {
        if (!active || sample == nullptr) {
            return;
        }
        const auto& pcm = sample->pcm;
        const size_t maxIndex = pcm.size() - 1;

        for (int32_t i = 0; i < numFrames; ++i) {
            const size_t idx = static_cast<size_t>(phase);
            if (idx >= maxIndex) {
                active = false;
                break;
            }
            const float frac = static_cast<float>(phase - static_cast<double>(idx));
            const float s0 = pcm[idx];
            const float s1 = pcm[idx + 1];
            const float raw = s0 + (s1 - s0) * frac;

            if (releasing) {
                env = std::max(0.0f, env - releaseStep);
                if (env <= 0.0f) {
                    active = false;
                    break;
                }
            } else if (env < 1.0f) {
                env = std::min(1.0f, env + attackStep);
            }

            const float mono = raw * env;
            outInterleaved[i * 2] += mono * gainL;
            outInterleaved[i * 2 + 1] += mono * gainR;
            phase += phaseIncrement;
        }
    }
};

}  // namespace ubeat
