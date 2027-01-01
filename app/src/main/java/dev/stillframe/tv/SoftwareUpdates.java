package dev.stillframe.tv;

import android.app.Activity;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import java.util.Date;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Only refresh release metadata in the background. Downloads require a remote click. */
final class SoftwareUpdates {
    private final Activity host;
    private final Consumer<String> badge;
    private final SharedPreferences prefs;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final String pkg;
    private final PackageInfo installed;
    private JSONObject offer;
    private boolean busy, visible, checking, closed, failed;
    private UpdatePanel dialog;
    private boolean onMain;
    private static final int MINT=0xff90efd5, BLUE=0xffbfdfff, PEACH=0xffffc69e;
    private String status = "Not checked yet";
    private static final long INTERVAL = 12*60*60*1000L;

    SoftwareUpdates(Activity host, Consumer<String> badge) {
        this.host=host;
        this.badge=badge;
        pkg=host.getPackageName();
        prefs=host.getSharedPreferences("software_updates",Context.MODE_PRIVATE);
        try {
            installed=host.getPackageManager().getPackageInfo(pkg,signatureFlags());
        } catch(PackageManager.NameNotFoundException e){throw new IllegalStateException(e);}
        if(prefs.getLong("last",0)>0)status="Up to date";
        try {
            String saved=prefs.getString("offer",null);
            if(saved!=null) offer=validate(new JSONObject(saved));
        } catch(Exception ignored){offer=null;}
    }
    private static int signatureFlags(){
        return Build.VERSION.SDK_INT>=28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
    }
    private static Signature[] signers(PackageInfo p){
        return Build.VERSION.SDK_INT>=28 ? p.signingInfo.getApkContentsSigners() : p.signatures;
    }
    private static long version(PackageInfo p){
        return Build.VERSION.SDK_INT>=28 ? p.getLongVersionCode() : p.versionCode;
    }
    private JSONObject validate(JSONObject release) throws Exception {
        if(!pkg.equals(release.getString("package")) ||
           !release.getString("version").matches("[0-9]{1,5}([.][0-9]{1,5}){2}") ||
           !release.getString("sha256").matches("[a-f0-9]{64}") ||
           release.getString("notes").length()>700) throw new IOException("Invalid release");
        return release.getLong("code")>version(installed) ? release : null;
    }
    private boolean automatic(){return prefs.getBoolean("automatic",true);}
    private void publish(){badge.accept(offer==null?"":offer.optString("version"));}
    private final Runnable timer=new Runnable(){
        @Override public void run(){
            if(!visible||closed)return;
            publish();
            long elapsed=System.currentTimeMillis()-prefs.getLong("last",0);
            if(automatic()&&!busy&&(elapsed<0||elapsed>=INTERVAL))check();
            ui.postDelayed(this,60*60*1000L);
        }
    };
    void resume(){visible=true;ui.removeCallbacks(timer);ui.postDelayed(timer,3000);}
    void pause(){visible=false;ui.removeCallbacks(timer);}
    void close(){closed=true;pause();worker.shutdownNow();if(dialog!=null)dialog.dismiss();}
    private String lastCheck(){
        long last=prefs.getLong("last",0);
        if(last==0)return "Never";
        Date date=new Date(last);
        return DateUtils.isToday(last)?"Today, "+DateFormat.getTimeFormat(host).format(date)
                :DateFormat.getMediumDateFormat(host).format(date);
    }
    void show(){showMain(false);}
    private void showMain(boolean focusToggle){
        if(!visible||closed)return;
        if(busy&&!checking){toast("Preparing the update…");return;}
        if(dialog!=null)dialog.dismiss();
        String next=offer==null?null:offer.optString("version");
        String state=checking?"Checking for updates…":failed?"Check failed · Try again":next!=null?"Update available":status;
        UpdatePanel panel=new UpdatePanel(host,"Software updates",state,
                checking?BLUE:failed?PEACH:next!=null||"Up to date".equals(status)?MINT:BLUE);
        onMain=true;
        dialog=panel;
        panel.versions(installed.versionName,next,lastCheck());
        panel.automatic(automatic(),()->{
            prefs.edit().putBoolean("automatic",!automatic()).apply();
            showMain(true);
        },focusToggle);
        if(!checking){
            if(next!=null){
                panel.action("Install",true,this::install);
                panel.action("What’s new",false,this::notes);
            }
            panel.action("Check now",next==null,this::check);
        }
        panel.action("Close",false,panel::dismiss);
        panel.present();
    }
    private void notes(){
        onMain=false;
        dialog.dismiss();
        UpdatePanel panel=new UpdatePanel(host,"What’s new","StillFrame "+offer.optString("version"),MINT);
        dialog=panel;
        String body=offer.optString("notes").trim();
        panel.message(body.isEmpty()?"No release notes for this version.":body,true);
        panel.action("Back",true,this::show);
        panel.setOnCancelListener(d->show());
        panel.present();
    }
    private void toast(String message){
        if(visible&&!closed)Toast.makeText(host,message,Toast.LENGTH_LONG).show();
    }
    private void check(){
        if(busy)return;
        busy=checking=true;
        refreshMain();
        worker.execute(()->{
            try {
                JSONObject next=validate(new JSONObject(new String(new UpdateFeed(host).metadata(),StandardCharsets.UTF_8)));
                ui.post(()->{
                    if(closed)return;
                    offer=next;
                    prefs.edit().putString("offer",next==null?null:next.toString())
                        .putLong("last",System.currentTimeMillis()).apply();
                    failed=false;
                    status=next==null?"Up to date":"Update available";
                    android.util.Log.i("StillFrameUpdates",status);
                    publish();
                    finishCheck();
                });
            }catch(Exception e){
                ui.post(()->{
                    failed=true;
                    finishCheck();
                });
            }
        });
    }
    private void finishCheck(){
        busy=checking=false;
        refreshMain();
    }
    private void refreshMain(){
        if(onMain&&dialog!=null&&dialog.isShowing())show();
    }
    private void install(){
        if(Build.VERSION.SDK_INT>=26 && !host.getPackageManager().canRequestPackageInstalls()){
            try{
                toast("Allow StillFrame to install apps, then return and select Install again.");
                host.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+pkg)));
            }catch(Exception e){toast("Enable Install unknown apps for StillFrame in Android Settings.");}
            return;
        }
        final JSONObject selected=offer;
        busy=true;
        onMain=false;
        dialog.dismiss();
        UpdatePanel progress=new UpdatePanel(host,"Software updates","Downloading and verifying…",BLUE);
        dialog=progress;
        progress.versions(installed.versionName,selected.optString("version"),lastCheck());
        progress.action("Cancel",true,progress::cancel);
        progress.present();
        worker.execute(()->{
            try{
                byte[] data=new UpdateFeed(host).apk(selected.getString("version"));
                verify(data,selected);
                ui.post(()->{
                    boolean proceed=visible&&!closed&&progress.isShowing();
                    progress.dismiss();
                    if(!proceed){busy=false;return;}
                    askToInstall(data,selected.optString("version"));
                });
            }catch(Exception e){
                ui.post(()->{
                    busy=false;
                    if(!progress.isShowing())return;
                    progress.dismiss();
                    show();
                    toast("Update could not be downloaded or verified. Check again.");
                });
            }
        });
    }
    private void askToInstall(byte[] data,String version){
        UpdatePanel panel=new UpdatePanel(host,"Install update?","Download verified",MINT);
        dialog=panel;
        panel.versions(installed.versionName,version,lastCheck());
        panel.message("Android will ask you to confirm. Your settings will be kept.",false);
        panel.setOnCancelListener(d->{busy=false;show();});
        panel.setOnDismissListener(d->{if(dialog==panel)dialog=null;});
        panel.action("Continue",true,()->{
            panel.dismiss();
            worker.execute(()->{
                try{submit(data);}catch(Exception e){ui.post(()->toast("Android could not open the installer."));}
                finally{ui.post(()->busy=false);}
            });
        });
        panel.action("Cancel",false,panel::cancel);
        panel.present();
    }
    private void verify(byte[] data,JSONObject selected) throws Exception {
        StringBuilder digest=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(data))
            digest.append(Integer.toHexString(256+(b&255)).substring(1));
        if(!digest.toString().equals(selected.getString("sha256")))throw new IOException("Checksum mismatch");
        File tmp=File.createTempFile("update-", ".apk",host.getCacheDir());
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);}
            PackageInfo next=host.getPackageManager().getPackageArchiveInfo(tmp.getPath(),signatureFlags());
            if(next==null||!pkg.equals(next.packageName)||version(next)<=version(installed)||
               version(next)!=selected.getLong("code")||!selected.getString("version").equals(next.versionName)||
               signers(installed)==null||signers(installed).length==0||
               !Arrays.equals(signers(installed),signers(next)))throw new IOException("Wrong release");
        }finally{tmp.delete();}
    }
    private void submit(byte[] bytes) throws Exception {
        PackageInstaller installer=host.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(pkg);
        params.setSize(bytes.length);
        if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
        int id=installer.createSession(params);
        try(PackageInstaller.Session session=installer.openSession(id)){
            try(OutputStream out=session.openWrite("base.apk",0,bytes.length)){
                out.write(bytes);session.fsync(out);
            }
            Intent callback=new Intent(host,UpdateResult.class);
            int flags=PendingIntent.FLAG_UPDATE_CURRENT;
            if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
            session.commit(PendingIntent.getBroadcast(host,id,callback,flags).getIntentSender());
        }catch(Exception e){installer.abandonSession(id);throw e;}
    }
}
