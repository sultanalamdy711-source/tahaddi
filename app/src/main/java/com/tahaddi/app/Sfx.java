package com.tahaddi.app;

import android.media.AudioManager;
import android.media.ToneGenerator;

/** أصوات بسيطة مولَّدة برمجيًا، بلا ملفات صوتية. */
public final class Sfx {
    private ToneGenerator tg;
    private final GameState state;

    public Sfx(GameState state) {
        this.state = state;
        try { tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 60); }
        catch (Throwable t) { tg = null; }
    }

    private void play(int tone, int ms) {
        if (tg == null || !state.sound) return;
        try { tg.startTone(tone, ms); } catch (Throwable ignored) { }
    }

    public void correct() { play(ToneGenerator.TONE_PROP_ACK, 160); }
    public void wrong() { play(ToneGenerator.TONE_PROP_NACK, 220); }
    public void tap() { play(ToneGenerator.TONE_PROP_BEEP, 40); }
    public void star() { play(ToneGenerator.TONE_PROP_PROMPT, 120); }

    public void release() {
        try { if (tg != null) tg.release(); } catch (Throwable ignored) { }
        tg = null;
    }
}
