package top.mirv.ican;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
final class Updater {
    static boolean busy;
    static final String API="https://api.github.com/repos/mirivlad/iCan/releases?per_page=20";
    static HttpURLConnection connect(String url)throws Exception{
        URL u=new URL(url);if(!"https".equals(u.getProtocol()))throw new IOException("HTTPS required");
        HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","iCan-Android");return c;
    }
    static int[] version(String s){java.util.regex.Matcher m=java.util.regex.Pattern.compile("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:-alpha(\\d+))?$").matcher(s);if(!m.matches())return null;return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),m.group(4)==null?Integer.MAX_VALUE:Integer.parseInt(m.group(4))};}
    static int compare(int[] a,int[] b){for(int i=0;i<a.length;i++){int c=Integer.compare(a[i],b[i]);if(c!=0)return c;}return 0;}
    static void check(Activity a,boolean manual){
        if(busy)return;android.content.SharedPreferences p=Meds.prefs(a);
        if(!manual&&(!p.getBoolean("auto_update",true)||System.currentTimeMillis()-p.getLong("update_checked",0)<86400000))return;
        busy=true;
        new Thread(()->{
            try{
                String current=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;int[] best=version(current);String tag=null,url=null;
                HttpURLConnection c=connect(API);ByteArrayOutputStream data=new ByteArrayOutputStream();
                try(InputStream in=c.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(data.size()+n>4000000)throw new IOException("Response too large");data.write(b,0,n);}}finally{c.disconnect();}
                JSONArray releases=new JSONArray(new String(data.toByteArray(),StandardCharsets.UTF_8));
                for(int i=0;i<releases.length();i++){JSONObject r=releases.getJSONObject(i);if(r.optBoolean("draft"))continue;String t=r.getString("tag_name");int[] v=version(t);if(v==null||compare(v,best)<=0)continue;
                    JSONArray assets=r.getJSONArray("assets");for(int j=0;j<assets.length();j++){JSONObject x=assets.getJSONObject(j);String u=x.getString("browser_download_url");if(x.getString("name").endsWith(".apk")&&u.startsWith("https://github.com/mirivlad/iCan/releases/download/")){best=v;tag=t;url=u;break;}}
                }
                p.edit().putLong("update_checked",System.currentTimeMillis()).apply();String t=tag,u=url;
                a.runOnUiThread(()->{busy=false;if(a.isFinishing()||a.isDestroyed())return;if(u==null){if(manual)toast(a,"Установлена актуальная версия");return;}new AlertDialog.Builder(a).setTitle("Доступно обновление "+t).setMessage("Скачать APK с GitHub и открыть системную установку?").setNegativeButton("Позже",null).setPositiveButton("Обновить",(d,w)->download(a,u)).show();});
            }catch(Exception e){a.runOnUiThread(()->{busy=false;if(manual)toast(a,"Не удалось проверить обновления");});}
        }).start();
    }
    static void toast(Activity a,String msg){android.widget.Toast.makeText(a,msg,android.widget.Toast.LENGTH_LONG).show();}
    static void download(Activity a,String url){if(busy)return;busy=true;toast(a,"Загрузка обновления…");
        new Thread(()->{File f=new File(a.getCacheDir(),"update.apk");try{
            HttpURLConnection c=connect(url);try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(f)){byte[] b=new byte[8192];int n;long size=0;while((n=in.read(b))!=-1){size+=n;if(size>100*1024*1024L)throw new IOException("APK too large");out.write(b,0,n);}}finally{c.disconnect();}
            PackageManager pm=a.getPackageManager();int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
            PackageInfo installed=pm.getPackageInfo(a.getPackageName(),flags),next=pm.getPackageArchiveInfo(f.getAbsolutePath(),flags);
            if(next==null||!installed.packageName.equals(next.packageName))throw new IOException("Package mismatch");
            long oldCode=Build.VERSION.SDK_INT>=28?installed.getLongVersionCode():installed.versionCode,newCode=Build.VERSION.SDK_INT>=28?next.getLongVersionCode():next.versionCode;
            Signature[] one=Build.VERSION.SDK_INT>=28?installed.signingInfo.getApkContentsSigners():installed.signatures,two=Build.VERSION.SDK_INT>=28?next.signingInfo.getApkContentsSigners():next.signatures;
            if(newCode<=oldCode||!new HashSet<>(Arrays.asList(one)).equals(new HashSet<>(Arrays.asList(two))))throw new IOException("Signature or version mismatch");
            a.runOnUiThread(()->{busy=false;if(!a.isFinishing()&&!a.isDestroyed())install(a);});
        }catch(Exception e){f.delete();a.runOnUiThread(()->{busy=false;toast(a,"Не удалось загрузить или проверить подпись APK");});}}).start();
    }
    static void install(Activity a){
        if(!a.getPackageManager().canRequestPackageInstalls()){
            new AlertDialog.Builder(a).setTitle("Разрешение Android").setMessage("Разрешите установку приложений из этого источника. Затем в настройках iCan нажмите «Установить скачанное обновление».").setNegativeButton("Отмена",null).setPositiveButton("Разрешить",(d,w)->a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())))).show();return;
        }
        try{a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://top.mirv.ican.update/update.apk"),"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){toast(a,"Не удалось открыть установщик");}
    }
}
