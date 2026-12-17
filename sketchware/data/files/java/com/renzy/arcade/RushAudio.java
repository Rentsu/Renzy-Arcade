package com.renzy.arcade;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.util.HashSet;
import java.util.Set;

/** Original step-sequenced synth; playback follows game position, not wall time. */
final class RushAudio {
    private static final String[] NAMES = {"arc58_kick", "arc58_hat", "arc58_hit",
        "rush24_bass", "rush24_lead", "rush24_clap"};
    private static final int[][] MELODY = {
        {0,7,12,7,3,7,10,7,5,12,8,12,7,10,14,10},
        {0,12,7,12,3,10,7,10,5,12,8,12,7,14,10,14},
        {0,7,12,15,3,10,15,12,5,12,17,12,7,14,19,14}
    };
    private static final int[] BASS = {0,3,5,7};
    private final SoundPool pool;
    private final Set<Integer> loaded = new HashSet<Integer>();
    private final int[] samples = new int[NAMES.length], streams = new int[NAMES.length];
    private boolean closed;
    RushAudio(Context c) {
        pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).build();
        pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            public void onLoadComplete(SoundPool source, int id, int status) {
                if (!closed && status == 0) loaded.add(id);
            }
        });
        for (int i=0;i<NAMES.length;i++) {
            int res=c.getResources().getIdentifier(NAMES[i],"raw",c.getPackageName());
            if(res!=0) samples[i]=pool.load(c,res,1);
        }
    }
    private void play(int i,float volume,float rate) {
        if(closed || !loaded.contains(samples[i])) return;
        if(streams[i]!=0) pool.stop(streams[i]);
        streams[i]=pool.play(samples[i],volume,volume,1,0,rate);
    }
    private float pitch(int semitone) {
        return (float)Math.pow(2, semitone/12.0);
    }
    void step(int level,int step) {
        if(step%2==0) play(0,.60f,1f);
        if(step%4==2) play(5,.40f,1f);
        play(1,step%2==0?.12f:.28f,1f);
        if(step%2==0) play(3,.48f,pitch(BASS[(step/8)%4]));
        // SoundPool supports rate up to 2; lead sample is tuned an octave high.
        play(4,.25f,pitch(MELODY[level][step%16]-12));
    }
    void crash() {
        play(2, .65f, .65f);
    }
    void clear() {
        play(4, .55f, 1.5f);
    }
    void stop() {
        if(closed) return;
        for(int i=0;i<streams.length;i++) {
            if(streams[i]!=0) pool.stop(streams[i]);
            streams[i]=0;
        }
    }
    void release() {
        if(closed) return;
        stop();
        closed = true;
        pool.release();
        loaded.clear();
    }
}
