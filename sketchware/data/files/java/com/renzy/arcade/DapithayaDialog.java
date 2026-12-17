package com.renzy.arcade;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.content.res.AssetFileDescriptor;
import android.os.Handler;
import android.os.Looper;
import java.io.IOException;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ScrollView;
import android.widget.TextView;
import java.lang.ref.WeakReference;

/** A private, replayable reward. Called only at safe gameplay checkpoints. */
final class DapithayaDialog {
    private static WeakReference<Dialog> active = new WeakReference<Dialog>(null);

    private static SharedPreferences prefs(Activity a) {
        return a.getSharedPreferences("renzy_arcade_v1", Context.MODE_PRIVATE);
    }

    static boolean pending(Activity a) {
        SharedPreferences p = prefs(a);
        return DapithayaMilestone.pending(p.getLong("xp", 0),
            p.getBoolean(DapithayaMilestone.SEEN_KEY, false));
    }

    static boolean reveal(Activity a, Runnable resume) {
        return pending(a) && show(a, true, resume);
    }

    static void replay(Activity a) {
        if (DapithayaMilestone.unlocked(prefs(a).getLong("xp", 0))) show(a, pending(a), null);
    }

    private static boolean show(final Activity a, final boolean first, final Runnable resume) {
        Dialog existing = active.get();
        if (a.isFinishing() || a.isDestroyed() || (existing != null && existing.isShowing())) return false;

        final MilestoneMusic music = new MilestoneMusic(a);
        final Dialog d = new Dialog(a) {
            @Override
            public void onWindowFocusChanged(boolean hasFocus) {
                super.onWindowFocusChanged(hasFocus);
                music.setVisible(hasFocus);
            }

            @Override
            protected void onStop() {
                music.release();
                super.onStop();
            }
        };
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View page = ArcadeLayouts.inflate(a, "arcade_dapithaya", null);
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff171923);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        d.setContentView(scroll);
        d.setCanceledOnTouchOutside(false);
        d.setCancelable(true);

        TextView kicker = ArcadeLayouts.view(page, "dapithaya_kicker");
        kicker.setText(first ? "LEVEL 100 · SECRET MILESTONE" : "DAPITHAYA · LEVEL 100");
        TextView title = ArcadeLayouts.view(page, "dapithaya_title");
        title.setTypeface(Typeface.create("serif", Typeface.BOLD));
        final String[] ids = {"dapithaya_stanza1", "dapithaya_stanza2", "dapithaya_stanza3"};
        for (String id : ids) {
            TextView stanza = ArcadeLayouts.view(page, id);
            stanza.setTypeface(Typeface.create("serif", Typeface.NORMAL));
            stanza.setLineSpacing(ArcadeStyle.dp(a, 3), 1f);
        }
        View close = ArcadeLayouts.view(page, "dapithaya_continue");
        close.setFocusable(true);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
            }
        });
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface dialog) {
                music.release();
                if (active.get() == d) active.clear();
                if (resume != null && !a.isFinishing() && !a.isDestroyed()) resume.run();
            }
        });
        try {
            d.show();
        } catch (WindowManager.BadTokenException e) {
            music.release();
            return false;
        }
        active = new WeakReference<Dialog>(d);
        music.prepare();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(-1, -1);
            w.setStatusBarColor(0xff171923);
            w.setNavigationBarColor(0xff171923);
        }
        if (first) {
            prefs(a).edit().putBoolean(DapithayaMilestone.SEEN_KEY, true).apply();
            for (int i = 0; i < ids.length; i++) {
                View stanza = ArcadeLayouts.view(page, ids[i]);
                stanza.setAlpha(0f);
                stanza.animate().alpha(1f).setStartDelay(350L + i * 700L).setDuration(650L).start();
            }
        }
        return true;
    }

    /** Playback belongs to the milestone dialog only. No network or new library. */
    private static final class MilestoneMusic implements AudioManager.OnAudioFocusChangeListener {
        private final Activity activity;
        private final AudioManager audio;
        private final Handler main = new Handler(Looper.getMainLooper());
        private MediaPlayer player;
        private boolean visible, ready, released, focused, requested, completed;

        MilestoneMusic(Activity activity) {
            this.activity = activity;
            audio = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
        }

        void prepare() {
            if (released || !prefs(activity).getBoolean("game_sounds", true)) return;
            try {
                player = new MediaPlayer();
                player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                try (AssetFileDescriptor fd = activity.getAssets().openFd("arcade_music/milestone_piano.ogg")) {
                    player.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                }
                player.setVolume(0.40f, 0.40f);
                player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                    public void onPrepared(MediaPlayer mp) {
                        if (released || player != mp) return;
                        ready = true;
                        updatePlayback();
                    }
                });
                player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                    public void onCompletion(MediaPlayer mp) {
                        completed = true;
                        abandonFocus();
                    }
                });
                player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                    public boolean onError(MediaPlayer mp, int what, int extra) {
                        release();
                        return true;
                    }
                });
                player.prepareAsync();
            } catch (IOException | RuntimeException e) {
                release();
            }
        }

        void setVisible(boolean value) {
            visible = value;
            if (!value) {
                pause();
                abandonFocus();
            } else {
                updatePlayback();
            }
        }

        private void updatePlayback() {
            if (released || !ready || !visible || completed || player == null || audio == null) return;
            if (!requested) {
                requested = true;
                focused = audio.requestAudioFocus(this, AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                if (!focused) requested = false;
            }
            if (focused) {
                try {
                    player.setVolume(0.40f, 0.40f);
                    if (!player.isPlaying()) player.start();
                } catch (RuntimeException e) {
                    release();
                }
            }
        }

        @Override
        public void onAudioFocusChange(final int change) {
            main.post(new Runnable() {
                public void run() {
                    if (released || !requested) return;
                    if (change == AudioManager.AUDIOFOCUS_GAIN) {
                        focused = true;
                        updatePlayback();
                    } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                        try {
                            if (player != null && ready) player.setVolume(0.12f, 0.12f);
                        }
                        catch (RuntimeException e) {
                            release();
                        }
                    } else {
                        focused = false;
                        pause();
                        if (change == AudioManager.AUDIOFOCUS_LOSS) abandonFocus();
                    }
                }
            });
        }

        private void pause() {
            if (player == null || !ready) return;
            try {
                if (player.isPlaying()) player.pause();
            }
            catch (RuntimeException e) {
                release();
            }
        }

        private void abandonFocus() {
            if (requested && audio != null) audio.abandonAudioFocus(this);
            requested = false;
            focused = false;
        }

        void release() {
            if (released) return;
            released = true;
            main.removeCallbacksAndMessages(null);
            abandonFocus();
            if (player != null) {
                player.release();
                player = null;
            }
        }
    }

    private DapithayaDialog() {
    }
}
