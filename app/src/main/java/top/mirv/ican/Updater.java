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
    static final String ROOT="https://api.github.com/repos/mirivlad/iCan/";
    static final String API=ROOT+"releases?per_page=20";
    static HttpURLConnection connect(String url)throws Exception{
        URL u=new URL(url);if(!"https".equals(u.getProtocol()))throw new IOException("HTTPS required");
        HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","iCan-Android");return c;
    }
    static int[] version(String s){java.util.regex.Matcher m=java.util.regex.Pattern.compile("^v?(\\d+)\\.(\\d+)\\.(\\d+)(?:-alpha(\\d+))?$").matcher(s);if(!m.matches())return null;return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),m.group(4)==null?Integer.MAX_VALUE:Integer.parseInt(m.group(4))};}
    static int compare(int[] a,int[] b){for(int i=0;i<a.length;i++){int c=Integer.compare(a[i],b[i]);if(c!=0)return c;}return 0;}
    static String fetch(String url)throws Exception{
        HttpURLConnection c=connect(url);c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache");c.setRequestProperty("Accept","application/vnd.github+json");
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        try(InputStream in=c.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(data.size()+n>4000000)throw new IOException("Response too large");data.write(b,0,n);}}finally{c.disconnect();}
        return new String(data.toByteArray(),StandardCharsets.UTF_8);
    }
    record Candidate(String tag,String url,int[] version){}
    static Candidate candidate(JSONObject r)throws JSONException{
        if(r.optBoolean("draft"))return null;String tag=r.getString("tag_name");int[] v=version(tag);if(v==null)return null;
        JSONArray assets=r.getJSONArray("assets");for(int j=0;j<assets.length();j++){JSONObject x=assets.getJSONObject(j);String u=x.getString("browser_download_url");if(x.getString("name").endsWith(".apk")&&u.startsWith("https://github.com/mirivlad/iCan/releases/download/"+tag+"/")&&"uploaded".equals(x.optString("state","uploaded")))return new Candidate(tag,u,v);}return null;
    }
    static Candidate discover(String current)throws Exception{
        int[] installed=version(current);if(installed==null)throw new IOException("Unknown installed version");
        Candidate best=null;Exception listError=null;
        try{JSONArray releases=new JSONArray(fetch(API));for(int i=0;i<releases.length();i++){Candidate c=candidate(releases.getJSONObject(i));if(c!=null&&compare(c.version(),best==null?installed:best.version())>0)best=c;}}catch(Exception e){listError=e;}
        // GitHub's unauthenticated release list can lag behind its tags and individual release endpoints.
        try{
            JSONArray tags=new JSONArray(fetch(ROOT+"tags?per_page=20"));List<String> newer=new ArrayList<>();
            for(int i=0;i<tags.length();i++){String tag=tags.getJSONObject(i).getString("name");int[] v=version(tag);if(v!=null&&compare(v,best==null?installed:best.version())>0)newer.add(tag);}
            newer.sort((a,b)->compare(version(b),version(a)));
            for(int i=0;i<Math.min(3,newer.size());i++){String tag=newer.get(i);
                try{Candidate c=candidate(new JSONObject(fetch(ROOT+"releases/tags/"+tag)));if(c!=null&&compare(c.version(),best==null?installed:best.version())>0){best=c;break;}}
                catch(Exception e){if(best==null&&i==Math.min(3,newer.size())-1)throw new IOException("New tag found, release not yet available",e);}
            }
            if(best==null&&!newer.isEmpty())throw new IOException("New tag found, APK not yet available");
            if(best==null&&listError!=null)throw listError;
        }catch(Exception e){if(best==null)throw e;}
        return best;
    }
    static void check(Activity a,boolean manual){
        if(busy)return;android.content.SharedPreferences p=Meds.prefs(a);
        if(!manual&&(!p.getBoolean("auto_update",true)||System.currentTimeMillis()-p.getLong("update_checked",0)<86400000))return;
        busy=true;
        new Thread(()->{
            try{
                String current=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;
                Candidate next=discover(current);
                p.edit().putLong("update_checked",System.currentTimeMillis()).apply();String t=next==null?null:next.tag(),u=next==null?null:next.url();
                a.runOnUiThread(()->{busy=false;if(a.isFinishing()||a.isDestroyed())return;if(u==null){if(manual)toast(a,"Новых опубликованных APK не найдено ("+current+")");return;}new AlertDialog.Builder(a).setTitle("Доступно обновление "+t).setMessage("Скачать APK с GitHub и открыть системную установку?").setNegativeButton("Позже",null).setPositiveButton("Обновить",(d,w)->download(a,u)).show();});
            }catch(Exception e){a.runOnUiThread(()->{busy=false;if(manual)new AlertDialog.Builder(a).setTitle("Не удалось проверить обновления").setMessage("GitHub может ещё не показывать новый релиз. Можно открыть страницу загрузок вручную.").setNegativeButton("Закрыть",null).setPositiveButton("Релизы",(d,w)->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/mirivlad/iCan/releases")))).show();});}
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
