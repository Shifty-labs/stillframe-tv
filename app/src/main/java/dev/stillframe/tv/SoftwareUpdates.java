package dev.stillframe.tv;

import android.app.Activity;
import android.app.AlertDialog;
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
    private boolean busy, visible, showResult, closed;
    private AlertDialog dialog;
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
        if(prefs.getLong("last",0)>0)status="Last check found no newer release";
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
            if(automatic()&&!busy&&(elapsed<0||elapsed>=INTERVAL))check(false);
            ui.postDelayed(this,60*60*1000L);
        }
    };
    void resume(){visible=true;ui.removeCallbacks(timer);ui.postDelayed(timer,3000);}
    void pause(){visible=false;ui.removeCallbacks(timer);}
    void close(){closed=true;pause();worker.shutdownNow();if(dialog!=null)dialog.dismiss();}
    void show(){
        if(!visible||closed)return;
        if(busy){showResult=true;toast(status);return;}
        if(dialog!=null)dialog.dismiss();
        String title="Software updates · "+installed.versionName;
        String description=offer==null?status:"Version "+offer.optString("version")+" available";
        String toggle="Automatic checks · "+(automatic()?"On":"Off");
        String[] options=offer==null?new String[]{"Check now",toggle,"Close"}:
                new String[]{"What’s new","Install "+offer.optString("version"),"Check now",toggle,"Close"};
        dialog=new AlertDialog.Builder(host).setTitle(title+"\n"+description)
                .setItems(options,(d,index)->{
                    if(options[index].startsWith("Install"))install();
                    else if("What’s new".equals(options[index])){
                        dialog=new AlertDialog.Builder(host).setTitle("What’s new")
                            .setMessage(offer.optString("notes")).setPositiveButton("Back",(a,b)->ui.post(this::show)).show();
                    }
                    else if("Check now".equals(options[index]))check(true);
                    else if(toggle.equals(options[index])){
                        prefs.edit().putBoolean("automatic",!automatic()).apply();
                        ui.post(this::show);
                    }
                }).show();
    }
    private void toast(String message){
        if(visible&&!closed)Toast.makeText(host,message,Toast.LENGTH_LONG).show();
    }
    private void check(boolean manual){
        showResult|=manual;
        if(busy)return;
        busy=true;status="Checking for updates…";
        if(manual)toast(status);
        worker.execute(()->{
            try {
                JSONObject next=validate(new JSONObject(new String(new UpdateFeed(host).metadata(),StandardCharsets.UTF_8)));
                ui.post(()->{
                    if(closed)return;
                    offer=next;
                    prefs.edit().putString("offer",next==null?null:next.toString())
                        .putLong("last",System.currentTimeMillis()).apply();
                    status=next==null?"Up to date":"Update available";
                    android.util.Log.i("StillFrameUpdates",status);
                    publish();
                    finishCheck();
                });
            }catch(Exception e){
                ui.post(()->{
                    status="Could not check for updates. Try again later.";
                    if(showResult)toast(status);
                    finishCheck();
                });
            }
        });
    }
    private void finishCheck(){
        busy=false;
        if(showResult)show();
        showResult=false;
    }
    private void install(){
        if(!host.getPackageManager().canRequestPackageInstalls()){
            try{
                toast("Allow StillFrame to install apps, then return and select Install again.");
                host.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+pkg)));
            }catch(Exception e){toast("Enable Install unknown apps for StillFrame in Android Settings.");}
            return;
        }
        final JSONObject selected=offer;
        busy=true;status="Downloading and verifying the update…";toast(status);
        worker.execute(()->{
            try{
                byte[] data=new UpdateFeed(host).apk(selected.getString("version"));
                verify(data,selected);
                ui.post(()->{
                    if(closed||!visible){busy=false;return;}
                    askToInstall(data,selected.optString("version"));
                });
            }catch(Exception e){ui.post(()->{busy=false;toast("Update could not be downloaded or verified. Check again.");});}
        });
    }
    private void askToInstall(byte[] data,String version){
        dialog=new AlertDialog.Builder(host).setTitle("Install StillFrame "+version+"?")
            .setMessage("Android will ask you to confirm. Your settings will be kept.")
            .setNegativeButton("Cancel",(d,w)->busy=false)
            .setOnCancelListener(d->busy=false)
            .setPositiveButton("Continue",(d,w)->worker.execute(()->{
                try{submit(data);}catch(Exception e){ui.post(()->toast("Android could not open the installer."));}
                finally{ui.post(()->busy=false);}
            })).show();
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
