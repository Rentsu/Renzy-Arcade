package com.renzy.arcade;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.app.Fragment;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.widget.Toast;
import java.io.*;
import java.security.KeyStore;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/** Profile actions backed by Android's document picker. No storage permission needed. */
public final class ProgressBackupScreen extends Fragment {
    private static final String TAG="arcade_progress_backup", ALIAS="renzy_arcade_backup_v1";
    private static final int EXPORT=710, IMPORT=711;
    private ProgressDialog busy;
    private boolean working;
    private PortableBackup.Export pendingExport;
    public ProgressBackupScreen() {}
    static void open(Activity a, boolean export) {
        ProgressBackupScreen f=(ProgressBackupScreen)a.getFragmentManager().findFragmentByTag(TAG);
        if(f==null) {
            f=new ProgressBackupScreen();
            a.getFragmentManager().beginTransaction().add(f,TAG).commitNow();
        }
        if (export) f.prepareExport();
        else f.pick(false);
    }
    private void pick(boolean export) {
        if(working || !alive()) return;
        Intent i=new Intent(export ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | (export ? Intent.FLAG_GRANT_WRITE_URI_PERMISSION : 0));
        i.setType(export ? "application/octet-stream" : "*/*");
        if(export) i.putExtra(Intent.EXTRA_TITLE,"RenzyArcade-"+new SimpleDateFormat("yyyyMMdd-HHmmss",
                Locale.US).format(new Date())+".rab");
        try {
            startActivityForResult(i, export?EXPORT:IMPORT);
        }
        catch (RuntimeException e) {
            pendingExport = null;
            ArcadeDialogs.info(getActivity(), "File picker unavailable", "No compatible document provider was found.");
        }
    }
    private boolean alive() {
        Activity a = getActivity();
        return a != null && !a.isFinishing() && !a.isDestroyed() && isAdded();
    }
    private SharedPreferences prefs(Activity a) {
        return a.getSharedPreferences("renzy_arcade_v1", 0);
    }
    private static synchronized SecretKey key(boolean create) throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS)) return (SecretKey)store.getKey(ALIAS,null);
        if(!create) return null;
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_SIGN | KeyProperties.PURPOSE_VERIFY)
            .setDigests(KeyProperties.DIGEST_SHA256).build());
        return generator.generateKey();
    }
    @Override public void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request!=EXPORT && request!=IMPORT) return;
        if (result != Activity.RESULT_OK || data == null || data.getData() == null || !alive() || working) {
            if (request == EXPORT) pendingExport = null;
            return;
        }
        if(request==EXPORT && pendingExport==null) {
            ArcadeDialogs.info(getActivity(), "Export interrupted",
                    "Your progress is safe. Start the export again from Profile.");
            return;
        }
        process(data.getData(),request==EXPORT,null);
    }
    private void beginBusy(Activity a,String message) {
        working = true;
        busy = new ProgressDialog(a, ArcadeStyle.dialogTheme());
        busy.setMessage(message);
        busy.setCancelable(false);
        busy.show();
    }
    private void prepareExport() {
        if(working || !alive()) return;
        final Activity a = getActivity();
        final Map<String, ?> values = prefs(a).getAll();
        pendingExport = null;
        beginBusy(a, "Preparing progress backup…");
        new Thread(new Runnable() { public void run() {
            try {
                SecretKey local=null;
                try {
                    local = key(true);
                } catch (Exception ignored) {
                    /* Portable backup remains available. */
                }
                final PortableBackup.Export prepared=PortableBackup.prepare(values,Math.max(0L,
                        System.currentTimeMillis()),local);
                a.runOnUiThread(new Runnable() { public void run() {
                    if (!alive() || getActivity() != a) return;
                    finishBusy();
                    if (prepared.omitted.isEmpty()) {
                        pendingExport = prepared;
                        pick(true);
                    }
                    else ArcadeDialogs.confirm(a,"Some data cannot be exported",
                        "These fields or saved games failed validation and will be omitted:\n\n"
                                +omissionSummary(prepared.omitted)+
                        "\n\nYour local progress will not be changed. Export the remaining valid data?",
                                "Export valid data", new Runnable() {
                            public void run() {
                            if (alive() && !working) {
                                pendingExport = prepared;
                                pick(true);
                            }
                        }});
                }});
            } catch(final Exception error) {
                android.util.Log.w("ArcadeBackup","Backup preflight failed",error);
                a.runOnUiThread(new Runnable() { public void run() {
                    if (!alive() || getActivity() != a) return;
                    finishBusy();
                    ArcadeDialogs.info(a,"Export unavailable",
                            error instanceof IOException && error.getMessage()!=null
                            && error.getMessage().contains("No player progress")
                        ? "There is no valid player progress to export yet. Play a game first."
                        :
                                "The backup could not be prepared. Your current progress is unchanged. Check the app log (ArcadeBackup) for details.");
                }});
            }
        }},"ArcadeBackupPrepare").start();
    }
    private static String omissionSummary(List<String> omitted) {
        android.util.Log.w("ArcadeBackup","Omitted fields: "+omitted);
        int shown=Math.min(6,omitted.size());
        return android.text.TextUtils.join("\n",omitted.subList(0,
                shown))+(shown<omitted.size()?"\n… and "+(omitted.size()-shown)+" more (see app log).":"");
    }
    private static void writeVerified(final Activity a,final Uri uri,byte[] bytes) throws IOException {
        PortableBackup.writeVerified(new PortableBackup.DocumentIO() {
            public OutputStream openWrite(String mode) throws IOException {
                return a.getContentResolver().openOutputStream(uri, mode);
            }
            public InputStream openRead() throws IOException {
                return a.getContentResolver().openInputStream(uri);
            }
        }, bytes, new PortableBackup.Wait() {
            public void pause(long millis) throws InterruptedException {
                Thread.sleep(millis);
            }
        });
    }
    private AlertDialog passwordDialog;
    private EditText passwordField(Activity a,String hint) {
        EditText e = new EditText(a);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setTextColor(ArcadeStyle.FG);
        e.setHintTextColor(ArcadeStyle.MUTED);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ArcadeStyle.ACCENT));
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(256)});
        e.setSaveEnabled(false);
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return e;
    }
    private static char[] chars(EditText e) {
        char[] p = new char[e.length()];
        e.getText().getChars(0, p.length, p, 0);
        return p;
    }
    // Only old encrypted RAB2 files need a passphrase. New exports never prompt.
    private void promptLegacy(final Uri uri) {
        final Activity a=getActivity();
        if(!alive() || working || passwordDialog!=null) return;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(24*a.getResources().getDisplayMetrics().density);
        box.setPadding(pad, 0, pad, 0);
        box.setBackgroundColor(ArcadeStyle.PANEL);
        TextView detail = new TextView(a);
        detail.setTextColor(ArcadeStyle.FG);
        detail.setText(
                "This is an older encrypted RAB2 backup. Enter its original passphrase. New backups do not require one.");
        box.addView(detail);
        final EditText first = passwordField(a, "Original backup passphrase");
        box.addView(first);
        final AlertDialog d=new AlertDialog.Builder(a, ArcadeStyle.dialogTheme())
            .setTitle("Unlock legacy backup").setView(box).setNegativeButton(
                "Cancel",null).setPositiveButton("Unlock",null).create();
        passwordDialog=d;
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface dialog) {
                first.getText().clear();
                if (passwordDialog == d)passwordDialog = null;
            }
        });
        d.show();
        if (d.getWindow() != null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
            char[] pass=chars(first);
            if (pass.length<12) {
                Arrays.fill(pass, '\0');
                first.setError("Enter the original passphrase");
                return;
            }
            d.dismiss();
            if (alive() && !working)process(uri, false, pass);
            else Arrays.fill(pass, '\0');
        }});
    }
    private void process(final Uri uri,final boolean export,final char[] pass) {
        final Activity a = getActivity();
        final PortableBackup.Export prepared = export ? pendingExport : null;
        if(export) pendingExport=null;
        beginBusy(a,export?"Writing and verifying progress backup…":"Checking backup…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    PortableBackup.Result restored=null;
                    if(export) {
                        if(prepared==null) throw new IOException("Missing prepared backup");
                        writeVerified(a,uri,prepared.bytes);
                    } else {
                        SecretKey local=null;
                        try {
                            local = key(false);
                        } catch (Exception ignored) {
                            /* Portable progress only. */
                        }
                        try(InputStream in=a.getContentResolver().openInputStream(uri)) {
                            if(in==null) throw new IOException("Cannot open file");
                            byte[] bytes=PortableBackup.read(in);
                            if(pass==null && PortableBackup.needsPassphrase(bytes)) {
                                a.runOnUiThread(new Runnable() {
                                    public void run() {
                                        if (!alive() || getActivity() != a)return;
                                        finishBusy();
                                        promptLegacy(uri);
                                    }
                                });
                                return;
                            }
                            restored=PortableBackup.decode(bytes,local,pass);
                        }
                    }
                    final PortableBackup.Result snapshot=restored;
                    a.runOnUiThread(new Runnable() { public void run() {
                        if (!alive() || getActivity() != a) return;
                        finishBusy();
                        if(export) ArcadeDialogs.info(a,"Backup exported",
                                "RAB3 file written and verified ("+prepared.bytes.length
                                +" bytes). Keep the file private."+
                            (prepared.omitted.isEmpty()?""
                                    :
                                    "\n\nSome invalid fields or saved games were omitted, as confirmed before export."));
                        else preview(snapshot);
                    }});
                } catch(final Exception e) {
                    android.util.Log.w("ArcadeBackup",export?"Export failed":"Import rejected",e);
                    a.runOnUiThread(new Runnable() { public void run() {
                        if (!alive() || getActivity() != a) return;
                        finishBusy();
                        ArcadeDialogs.info(a,export?"Export failed":"Backup rejected",
                                export?
                                "The backup could not be written and verified. Do not use the incomplete file. Choose another location and try again. Your progress is unchanged.":((e instanceof IOException && "Backup contains no player progress".equals(e.getMessage()))?"This backup contains no player progress.":(pass!=null?"Incorrect passphrase, damaged or unsupported backup, or unreadable file.":"Empty, damaged or unsupported backup, or unreadable file."))+" Your current progress was not changed.");
                    }});
                } finally {
                    if (pass != null)Arrays.fill(pass, '\0');
                }
            }
        },"ArcadeBackupIO").start();
    }
    private void finishBusy() {
        working = false;
        if (busy != null) {
            busy.dismiss();
            busy = null;
        }
    }
    @Override public void onDestroy() {
        pendingExport = null;
        if (passwordDialog != null)passwordDialog.dismiss();
        finishBusy();
        super.onDestroy();
    }
    private void preview(final PortableBackup.Result snapshot) {
        final Activity a = getActivity();
        Object xp = snapshot.values.get("xp");
        String date=DateFormat.getDateTimeInstance().format(new Date(snapshot.date));
        String detail="Created: "+date+"\nXP: "+(xp==null?"Not included":xp)+"\nSaved slots: "+snapshot.originalSlots
                +"\n\n";
        detail+=(snapshot.encrypted?"RAB2: passphrase authentication verified.\n"
                :"Unencrypted backup: checksum verified.\n");
        detail+=(snapshot.local?"Original installation authenticated.\n"
                :"Original installation not authenticated. Only validated portable data can be imported.\n");
        detail+="Restorable slots: "+snapshot.restoredSlots+" / "+snapshot.originalSlots+".\n";
        if(snapshot.restoredSlots<snapshot.originalSlots)detail+="Some unfinished games will not transfer.\n";
        if(!snapshot.encrypted &&
                !snapshot.local)detail+="Portable progress is not authenticated. Only restore files you trust.\n";
        detail+="\n";
        detail+=
                "Only fields and saved games present in this backup will replace their current values. Missing fields and saved games stay on this device. Included values may be older or lower. Export your current progress first if needed.";
        ArcadeDialogs.confirm(a,"Restore progress?",detail,"Restore included data",new Runnable() {
            public void run() {
                if (alive()) restore(snapshot);
            }
        });
    }
    private static void put(SharedPreferences.Editor editor,String k,Object v) {
        if(v instanceof String) editor.putString(k,(String)v);
        else if(v instanceof Long) editor.putLong(k,(Long)v);
        else if(v instanceof Integer) editor.putInt(k,(Integer)v);
        else if(v instanceof Boolean) editor.putBoolean(k,(Boolean)v);
        else if(v instanceof Float) editor.putFloat(k,(Float)v);
        else if(v instanceof Set) {
            @SuppressWarnings("unchecked") Set<String> set = (Set<String>)v;
            editor.putStringSet(k, new HashSet<String>(set));
        }
    }
    private static boolean write(SharedPreferences p, Map<String,?> values, boolean rollback) {
        SharedPreferences.Editor e=p.edit();
        if(rollback) for(String k:ProgressBackup.knownKeys()) e.remove(k);
        for(Map.Entry<String,?> v:values.entrySet()) if(ProgressBackup.knownKeys().contains(v.getKey())) put(e,
                v.getKey(),v.getValue());
        return e.commit();
    }
    private void restore(PortableBackup.Result snapshot) {
        Activity a=getActivity();
        final Map<String,Object> updates;
        try {
            updates = PortableBackup.restoreUpdates(snapshot);
        }
        catch (IOException invalid) {
            ArcadeDialogs.info(a, "Backup rejected",
                    "Invalid or empty player progress. Your current progress was not changed.");
            return;
        }
        SharedPreferences p = prefs(a);
        Map<String, ?> previous = p.getAll();
        // Only available from Profile with no active game. Commit before rebuilding the in-memory profile.
        if(!write(p,updates,false)) {
            boolean rolledBack=write(p,previous,true);
            ArcadeDialogs.info(a,"Restore failed",
                    rolledBack?"Original progress was restored. Check available storage and try again."
                    :"Storage write failed, including rollback. Keep your backup file and check available storage.");
            if(!rolledBack) a.recreate();
            return;
        }
        Toast.makeText(a,"Included progress restored",Toast.LENGTH_LONG).show();
        a.recreate();
    }
}
