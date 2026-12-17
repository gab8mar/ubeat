#include "VoiceDsp.h"

#include <algorithm>
#include <array>
#include <cmath>

namespace ubeat {
namespace {

float readLinear(const std::vector<float>& buf, double pos) {
    if (buf.empty()) return 0.0f;
    if (pos <= 0.0) return buf.front();
    const size_t maxIdx = buf.size() - 1;
    if (pos >= static_cast<double>(maxIdx)) return buf.back();
    const size_t i0 = static_cast<size_t>(pos);
    const float frac = static_cast<float>(pos - static_cast<double>(i0));
    return buf[i0] + (buf[i0 + 1] - buf[i0]) * frac;
}

// Overlap-add granular time-preserving pitch shift.
std::vector<float> pitchShiftPreserveLength(
    const std::vector<float>& in,
    int sampleRate,
    float pitchRatio
) {
    if (in.size() < 64) return in;
    const int grainSize = std::max(512, sampleRate / 22);  // ~45 ms
    const int hopOut = grainSize / 2;
    const double hopIn = static_cast<double>(hopOut) / static_cast<double>(pitchRatio);
    std::vector<float> out(in.size(), 0.0f);
    std::vector<float> norm(in.size(), 0.0f);

    std::vector<float> window(grainSize);
    for (int i = 0; i < grainSize; ++i) {
        window[i] = 0.5f * (1.0f - std::cos(2.0f * 3.14159265f * i / (grainSize - 1)));
    }

    double inPos = 0.0;
    for (size_t outPos = 0; outPos < in.size(); outPos += static_cast<size_t>(hopOut)) {
        for (int i = 0; i < grainSize; ++i) {
            const size_t dst = outPos + static_cast<size_t>(i);
            if (dst >= in.size()) break;
            const double srcPos = inPos + static_cast<double>(i) * static_cast<double>(pitchRatio);
            if (srcPos >= static_cast<double>(in.size())) break;
            const float sample = readLinear(in, srcPos) * window[i];
            out[dst] += sample;
            norm[dst] += window[i];
        }
        inPos += static_cast<double>(hopOut);
    }

    for (size_t i = 0; i < out.size(); ++i) {
        if (norm[i] > 1e-4f) {
            out[i] = std::clamp(out[i] / norm[i], -1.0f, 1.0f);
        } else {
            out[i] = in[i];
        }
    }
    return out;
}

std::vector<float> applyReverb(const std::vector<float>& in, int sampleRate) {
    const std::array<int, 4> combDelaysMs = {29, 37, 43, 53};
    const std::array<float, 4> combGains = {0.76f, 0.74f, 0.71f, 0.68f};
    const size_t tail = static_cast<size_t>(sampleRate * 0.65);
    std::vector<float> padded(in.size() + tail, 0.0f);
    std::copy(in.begin(), in.end(), padded.begin());

    std::vector<float> wet(padded.size(), 0.0f);
    for (size_t c = 0; c < combDelaysMs.size(); ++c) {
        const size_t d = static_cast<size_t>((combDelaysMs[c] * sampleRate) / 1000);
        std::vector<float> delayLine(std::max<size_t>(1, d), 0.0f);
        size_t idx = 0;
        const float g = combGains[c];
        for (size_t i = 0; i < padded.size(); ++i) {
            const float delayed = delayLine[idx];
            delayLine[idx] = padded[i] + delayed * g;
            idx = (idx + 1) % delayLine.size();
            wet[i] += delayed * 0.25f;
        }
    }

    std::vector<float> out(padded.size(), 0.0f);
    for (size_t i = 0; i < padded.size(); ++i) {
        out[i] = std::tanh(padded[i] * 0.85f + wet[i] * 0.48f);
    }
    return out;
}

std::vector<float> applyEchoDelay(const std::vector<float>& in, int sampleRate, float bpm) {
    const float safeBpm = std::clamp(bpm, 60.0f, 200.0f);
    const float delaySec = 30.0f / safeBpm;  // Corchea sincronizada al BPM
    const size_t delaySamples = std::max<size_t>(1, static_cast<size_t>(delaySec * sampleRate));
    const size_t tail = delaySamples * 3;
    std::vector<float> out(in.size() + tail, 0.0f);
    std::copy(in.begin(), in.end(), out.begin());

    for (size_t i = delaySamples; i < out.size(); ++i) {
        out[i] = std::tanh(out[i] + out[i - delaySamples] * 0.44f);
    }
    return out;
}

std::vector<float> applyRobotRadio(const std::vector<float>& in, int sampleRate) {
    std::vector<float> out(in.size(), 0.0f);
    float hp = 0.0f;
    float prevIn = 0.0f;
    float lp = 0.0f;
    const float carrierFreq = 65.0f;

    for (size_t i = 0; i < in.size(); ++i) {
        const float x = in[i];
        hp = 0.88f * (hp + x - prevIn);
        prevIn = x;
        lp = lp + 0.32f * (hp - lp);
        const float mod = 0.55f + 0.45f * std::sin(2.0f * 3.14159265f * carrierFreq * i / sampleRate);
        out[i] = std::tanh(lp * mod * 2.2f);
    }
    return out;
}

}  // namespace

std::vector<float> processVoiceBuffer(
    const float* input,
    size_t length,
    int sampleRate,
    int presetId,
    float bpm
) {
    if (input == nullptr || length == 0) {
        return {};
    }
    const int safeRate = std::max(8000, sampleRate);
    std::vector<float> in(input, input + length);

    switch (static_cast<VocalPresetId>(presetId)) {
        case VocalPresetId::REVERB:
            return applyReverb(in, safeRate);
        case VocalPresetId::ECHO_DELAY:
            return applyEchoDelay(in, safeRate, bpm);
        case VocalPresetId::AUTOTUNE_PITCH: {
            auto shifted = pitchShiftPreserveLength(in, safeRate, 1.018f);
            std::vector<float> out(in.size(), 0.0f);
            for (size_t i = 0; i < in.size(); ++i) {
                out[i] = std::tanh(in[i] * 0.65f + shifted[i] * 0.45f);
            }
            return out;
        }
        case VocalPresetId::DEEP_VOICE:
            return pitchShiftPreserveLength(in, safeRate, 0.78f);
        case VocalPresetId::CHIPMUNK:
            return pitchShiftPreserveLength(in, safeRate, 1.35f);
        case VocalPresetId::ROBOT_RADIO:
            return applyRobotRadio(in, safeRate);
        case VocalPresetId::NONE:
        default:
            return in;
    }
}

}  // namespace ubeat
