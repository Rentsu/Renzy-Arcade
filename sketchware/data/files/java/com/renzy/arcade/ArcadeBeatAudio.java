package com.renzy.arcade;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.util.HashSet;
import java.util.Set;

/** Short original percussion samples, preloaded and released with the game screen. */
final class ArcadeBeatAudio {
    private final SoundPool pool;
    private final int[] samples = new int[3];
    private final int[] streams = new int[3];
    private final Set<Integer> ready = new HashSet<Integer>();
    private boolean released;
    ArcadeBeatAudio(Context context) {
        AudioAttributes attributes =
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build();
        pool = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build();
        pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            public void onLoadComplete(SoundPool source, int id, int status) {
                if (!released && status == 0) ready.add(id);
            }
        });
        String[] names = {
            "arc58_kick", "arc58_hat", "arc58_hit"
        };
        for (int i = 0; i < names.length; i++) {
            int resource = context.getResources().getIdentifier(names[i], "raw", context.getPackageName());
            if (resource != 0) samples[i] = pool.load(context, resource, 1);
        }
    }
    void play(int index, float volume) {
        if (released || !ready.contains(samples[index])) return;
        if (streams[index] != 0) pool.stop(streams[index]);
        streams[index] = pool.play(samples[index], volume, volume, 1, 0, 1f);
    }
    void stop() {
        if (released) return;
        for (int i = 0; i < streams.length; i++) {
            if (streams[i] != 0) pool.stop(streams[i]);
            streams[i] = 0;
        }
    }
    void release() {
        if (released) return;
        stop();
        released = true;
        pool.release();
        ready.clear();
    }
}
