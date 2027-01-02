package dev.stillframe.tv;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Optional Fire TV helper. No network access until the viewer selects Download. */
final class HomeButtonSetup {
    static final String PACKAGE="io.github.toolicious.homeonfire";
    // Exact upstream v1.5.2-dev02 release asset. Review and change with UpdateFeed.homeOnFire().
    private static final String SHA256="fb50e968546b2ef3d5586d9faeb520df4729928dbac92636174fdfe6ed70178b";
    private static final int MINT=0xff90efd5, PEACH=0xffffc69e;
    private final Activity host;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private UpdatePanel panel;
    private boolean closed;

    HomeButtonSetup(Activity host){this.host=host;}
    void close(){
        closed=true;
        worker.shutdownNow();
        if(panel!=null)panel.dismiss();
    }
    private boolean installed(){
        try{
            host.getPackageManager().getPackageInfo(PACKAGE,0);
            return true;
        }catch(PackageManager.NameNotFoundException absent){return false;}
    }
    private UpdatePanel screen(String state,int color){
        if(panel!=null)panel.dismiss();
        panel=new UpdatePanel(host,"Home button setup",state,color);
        return panel;
    }
    void show(){
        if(closed||host.isFinishing())return;
        boolean ready=installed();
        UpdatePanel p=screen(ready?"Home on Fire installed":"Optional  ·  Home on Fire beta",MINT);
        String target=host.getString(R.string.app_name);
        String service=Build.VERSION.SDK_INT==25?"Background service":"Accessibility service";
        p.guide(ready?"Choose "+target+" as the target app in Home on Fire. Enable "+service+" and Replace Home button.\n\nScan for the one-time ADB setup if needed."
                :"Use the Fire TV remote’s Home button to open "+target+". Home on Fire is a separate app by toolicious.\n\nScan for setup instructions. You’ll need a computer and ADB once.");
        if(ready)p.action("Open Home on Fire",true,this::launch);
        else p.action("Download beta",true,this::download);
        p.action("Setup steps",false,this::steps);
        p.action("Close",false,p::dismiss);
        p.present();
    }
    private void steps(){
        boolean legacy=Build.VERSION.SDK_INT==25;
        UpdatePanel p=screen(legacy?"Fire OS 6":"Fire TV",MINT);
        p.guide("1. Install Home on Fire.\n2. Scan the code and follow the "+
            (legacy?"Fire OS 6 overlay":"Fire OS accessibility")+" instructions on GitHub.\n3. Choose "+host.getString(R.string.app_name)+
            " as the target and enable the service.\n4. Press Home once to test. Keep Amazon Home installed.");
        p.action("Back",true,this::show);
        p.setOnCancelListener(d->show());
        p.present();
    }
    private void launch(){
        PackageManager pm=host.getPackageManager();
        Intent open=pm.getLeanbackLaunchIntentForPackage(PACKAGE);
        if(open==null)open=pm.getLaunchIntentForPackage(PACKAGE);
        try{
            if(open!=null){panel.dismiss();host.startActivity(open);return;}
        }catch(RuntimeException ignored){}
        error("Open Home on Fire from Your Apps & Channels.");
    }
    private void error(String message){
        if(closed||host.isFinishing())return;
        UpdatePanel p=screen("Setup help",PEACH);
        p.guide(message+"\n\nScan for the developer’s GitHub instructions.");
        p.action("Back",true,this::show);
        p.action("Close",false,p::dismiss);
        p.present();
    }
    private void download(){
        if(installed()){show();return;}
        if(Build.VERSION.SDK_INT>=26&&!host.getPackageManager().canRequestPackageInstalls()){
            UpdatePanel p=screen("Installation permission",PEACH);
            p.guide("Allow "+host.getString(R.string.app_name)+" to install unknown apps, then return and select Download beta again. You can revoke access afterwards.");
            p.action("Open settings",true,()->{
                try{
                    host.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:"+host.getPackageName())));
                    show();
                }catch(RuntimeException missing){error("Check Install unknown apps in Fire TV Developer Options.");}
            });
            p.action("Cancel",false,p::dismiss);
            p.present();
            return;
        }
        UpdatePanel progress=screen("Downloading from GitHub…",MINT);
        progress.message("Checking Home on Fire v1.5.2-dev02 before installation.",false);
        progress.action("Cancel",true,progress::dismiss);
        progress.present();
        worker.execute(()->{
            try{
                byte[] data=UpdateFeed.homeOnFire();
                StringBuilder digest=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(data))
                    digest.append(Integer.toHexString(256+(b&255)).substring(1));
                if(!SHA256.contentEquals(digest))throw new IOException("Unexpected download");
                host.runOnUiThread(()->{
                    if(!closed&&progress.isShowing()&&!host.isFinishing())confirm(data);
                });
            }catch(Exception failure){
                host.runOnUiThread(()->{
                    if(progress.isShowing())error("Could not download or verify the helper. Nothing was installed.");
                });
            }
        });
    }
    private void confirm(byte[] data){
        UpdatePanel p=screen("Home on Fire  ·  v1.5.2-dev02",MINT);
        p.message("Install this third-party beta from toolicious? Fire TV will ask for confirmation. "+
                (Build.VERSION.SDK_INT==25?"If blocked, enable Apps from Unknown Sources in Developer Options, then turn it off after installation. ":"")+
                "You’ll still need a one-time ADB setup.",false);
        p.action("Install",true,()->{
            p.dismiss();
            worker.execute(()->{
                try{UpdateResult.submit(host,PACKAGE,data);}
                catch(Exception failure){host.runOnUiThread(()->error("Fire TV could not open the installer. Check Developer Options."));}
            });
        });
        p.action("Cancel",false,this::show);
        p.setOnDismissListener(d->{if(panel==p)panel=null;});
        p.present();
    }
}
