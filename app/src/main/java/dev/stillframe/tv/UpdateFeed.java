package dev.stillframe.tv;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;

/** No arbitrary download URLs from the release manifest. */
final class UpdateFeed {
    private static final String RELEASES="https://github.com/Shifty-labs/stillframe-tv/releases/";
    private final String edition;
    UpdateFeed(Context context){
        edition=context.getPackageName().endsWith(".lite")?"lite":"full";
    }
    byte[] metadata() throws Exception {
        // Avoid stale redirects to the previous GitHub release after publishing.
        long minute=System.currentTimeMillis()/60000L;
        return get("latest/download/"+edition+".json?check="+minute,16384);
    }
    byte[] apk(String version) throws Exception {
        return get("download/v"+version+"/stillframe-"+edition+"-"+version+".apk",64*1024*1024);
    }
    static byte[] homeOnFire() throws Exception {
        return download(new URL("https://github.com/toolicious/home-on-fire/releases/download/v1.5.2-dev02/home-on-fire.apk"), 4*1024*1024);
    }
    private byte[] get(String path,int limit) throws Exception {
        return download(new URL(RELEASES+path),limit);
    }
    private static byte[] download(URL url,int limit) throws Exception {
        for(int i=0;i<5;i++){
            if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null||
                !(url.getHost().equals("github.com")||url.getHost().equals("release-assets.githubusercontent.com")||
                  url.getHost().equals("objects.githubusercontent.com")))throw new IOException("Unexpected release host");
            HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
            try{
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(30000);
                conn.setUseCaches(false);
                int code=conn.getResponseCode();
                if(code==301||code==302||code==303||code==307||code==308){
                    url=new URL(url,conn.getHeaderField("Location"));continue;
                }
                if(code!=200)throw new IOException("Release unavailable");
                try(InputStream in=conn.getInputStream()){
                    ByteArrayOutputStream out=new ByteArrayOutputStream();
                    byte[] buf=new byte[16384];int n;
                    while((n=in.read(buf))!=-1){
                        if(out.size()+n>limit)throw new IOException("Release too large");
                        out.write(buf,0,n);
                    }
                    return out.toByteArray();
                }
            }finally{conn.disconnect();}
        }
        throw new IOException("Too many redirects");
    }
}
