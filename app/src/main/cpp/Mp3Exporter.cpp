#include "Mp3Exporter.h"

#include <cstdio>
#include <vector>
#include "third_party/lame/include/lame.h"

namespace ubeat {

struct Mp3EncoderSession {
    lame_t lame = nullptr;
    FILE* file = nullptr;
    std::vector<unsigned char> mp3Buffer;
};

void* openMp3Encoder(const char* outputPath, int sampleRate, int bitrateKbps) {
    if (outputPath == nullptr) return nullptr;
    FILE* file = std::fopen(outputPath, "wb");
    if (file == nullptr) return nullptr;

    lame_t lame = lame_init();
    if (lame == nullptr) {
        std::fclose(file);
        return nullptr;
    }

    const int safeRate = sampleRate > 8000 ? sampleRate : 44100;
    const int safeBitrate = (bitrateKbps == 128 || bitrateKbps == 192 || bitrateKbps == 320)
        ? bitrateKbps
        : 192;

    lame_set_num_channels(lame, 2);
    lame_set_in_samplerate(lame, safeRate);
    lame_set_brate(lame, safeBitrate);
    lame_set_mode(lame, JOINT_STEREO);
    lame_set_quality(lame, 5);

    if (lame_init_params(lame) < 0) {
        lame_close(lame);
        std::fclose(file);
        return nullptr;
    }

    auto* session = new Mp3EncoderSession();
    session->lame = lame;
    session->file = file;
    session->mp3Buffer.resize(16384);
    return session;
}

int writeMp3Float(void* handle, const float* left, const float* right, int numFrames) {
    auto* session = static_cast<Mp3EncoderSession*>(handle);
    if (session == nullptr || session->lame == nullptr || session->file == nullptr ||
        left == nullptr || right == nullptr || numFrames <= 0) {
        return -1;
    }

    const size_t needed = static_cast<size_t>(numFrames * 1.25 + 7200);
    if (session->mp3Buffer.size() < needed) {
        session->mp3Buffer.resize(needed);
    }

    const int encoded = lame_encode_buffer_ieee_float(
        session->lame,
        left,
        right,
        numFrames,
        session->mp3Buffer.data(),
        static_cast<int>(session->mp3Buffer.size())
    );
    if (encoded < 0) {
        return encoded;
    }
    if (encoded > 0) {
        std::fwrite(session->mp3Buffer.data(), 1, static_cast<size_t>(encoded), session->file);
    }
    return encoded;
}

bool closeMp3Encoder(void* handle) {
    auto* session = static_cast<Mp3EncoderSession*>(handle);
    if (session == nullptr) return false;

    bool ok = true;
    if (session->lame != nullptr && session->file != nullptr) {
        const int flushed = lame_encode_flush(
            session->lame,
            session->mp3Buffer.data(),
            static_cast<int>(session->mp3Buffer.size())
        );
        if (flushed > 0) {
            std::fwrite(session->mp3Buffer.data(), 1, static_cast<size_t>(flushed), session->file);
        } else if (flushed < 0) {
            ok = false;
        }
        lame_mp3_tags_fid(session->lame, session->file);
    }

    if (session->file != nullptr) {
        std::fclose(session->file);
    }
    if (session->lame != nullptr) {
        lame_close(session->lame);
    }
    delete session;
    return ok;
}

}  // namespace ubeat
