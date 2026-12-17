package com.ubeat.app.audio

import com.ubeat.app.model.InstrumentCategory

enum class SoundSlot(
    val id: Int,
    val assetFileName: String,
    val rootMidi: Int
) {
    DRUMS_KICK(0, "drums_kick.wav", 60),
    DRUMS_TOM(1, "drums_tom.wav", 60),
    CLAPS(2, "claps.wav", 60),
    SNARE(3, "snare.wav", 60),
    HIHAT_CLOSED(4, "hihat_closed.wav", 60),
    HIHAT_OPEN(5, "hihat_open.wav", 60),
    BASS(6, "bass_c2.wav", 36),
    PIANO(7, "piano_c4.wav", 60),
    VIOLIN(8, "violin_c4.wav", 60),
    SYNTH(9, "synth_c4.wav", 60),
    VOCALS(10, "vox_chop.wav", 60),
    SFX_RISER(11, "sfx_riser.wav", 60),
    SFX_IMPACT(12, "sfx_impact.wav", 60);

    companion object {
        fun resolve(category: InstrumentCategory, lane: Int = 0): SoundSlot = when (category) {
            InstrumentCategory.DRUMS -> when (lane) {
                1 -> SNARE
                2 -> HIHAT_CLOSED
                3 -> DRUMS_TOM
                else -> DRUMS_KICK
            }
            InstrumentCategory.CLAPS -> CLAPS
            InstrumentCategory.SNARE -> SNARE
            InstrumentCategory.HI_HAT -> if (lane == 1 || lane == 3) HIHAT_OPEN else HIHAT_CLOSED
            InstrumentCategory.BASS -> BASS
            InstrumentCategory.PIANO -> PIANO
            InstrumentCategory.VIOLIN -> VIOLIN
            InstrumentCategory.SYNTH -> SYNTH
            InstrumentCategory.VOCALS -> VOCALS
            InstrumentCategory.SFX -> if (lane % 2 == 1) SFX_RISER else SFX_IMPACT
        }
    }
}
