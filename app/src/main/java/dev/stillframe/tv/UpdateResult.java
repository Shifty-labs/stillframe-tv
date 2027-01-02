package dev.stillframe.tv;

import android.app.PendingIntent;
import android.os.Build;
import java.io.OutputStream;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

public final class UpdateResult extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent){
        boolean helper=HomeButtonSetup.PACKAGE.equals(intent.getAction());
        int status=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
        if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
            Intent confirm=intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if(confirm!=null)try{
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }catch(RuntimeException ignored){}
        }
        if(status!=PackageInstaller.STATUS_SUCCESS)
            Toast.makeText(context,helper?"Home on Fire was not installed. See Home button setup for help.":"Update cancelled or unavailable. Your version is unchanged.",Toast.LENGTH_LONG).show();
    }
    static void submit(Context host,String pkg,byte[] bytes) throws Exception {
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
            Intent callback=new Intent(host,UpdateResult.class).setAction(pkg);
            int flags=PendingIntent.FLAG_UPDATE_CURRENT;
            if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
            session.commit(PendingIntent.getBroadcast(host,id,callback,flags).getIntentSender());
        }catch(Exception e){installer.abandonSession(id);throw e;}
    }
}
