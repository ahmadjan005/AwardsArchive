package com.janajreh.awards;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.webkit.*;
import android.widget.Toast;
import android.view.*;
import java.io.*;
public class MainActivity extends Activity {
  private WebView web; private ValueCallback<Uri[]> fileCb;
  private static final String HOST="app.awards.local";
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    getWindow().setStatusBarColor(0xFF0B0A08);getWindow().setNavigationBarColor(0xFF0B0A08);
    web=new WebView(this); setContentView(web);
    WebSettings s=web.getSettings();
    s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setDatabaseEnabled(true);
    s.setAllowFileAccess(false);s.setMediaPlaybackRequiresUserGesture(true);s.setTextZoom(100);
    web.setBackgroundColor(0xFF0B0A08);
    web.addJavascriptInterface(new Bridge(),"AndroidBridge");
    web.setWebViewClient(new WebViewClient(){
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r){
        Uri u=r.getUrl();
        if(!HOST.equals(u.getHost())) return null;
        String p=u.getPath(); if(p==null||p.equals("/")) p="/index.html";
        try{ InputStream in=getAssets().open("web"+p);
          String mime=p.endsWith(".html")?"text/html":p.endsWith(".json")?"application/json":p.endsWith(".jpg")?"image/jpeg":p.endsWith(".png")?"image/png":"application/octet-stream";
          WebResourceResponse res=new WebResourceResponse(mime,"utf-8",in);
          java.util.Map<String,String> h=new java.util.HashMap<>();h.put("Access-Control-Allow-Origin","*");h.put("Cache-Control","max-age=31536000");res.setResponseHeaders(h);return res;
        }catch(IOException e){ return new WebResourceResponse("text/plain","utf-8",404,"Not Found",null,null); }
      }
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){
        Uri u=r.getUrl(); if(HOST.equals(u.getHost())) return false;
        try{ startActivity(new Intent(Intent.ACTION_VIEW,u)); }catch(Exception e){}
        return true;
      }
    });
    web.setWebChromeClient(new WebChromeClient(){
      @Override public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p){
        if(fileCb!=null) fileCb.onReceiveValue(null); fileCb=cb;
        Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");
        try{ startActivityForResult(Intent.createChooser(i,"Choose file"),42);}catch(Exception e){fileCb=null;return false;}
        return true;
      }
    });
    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
    if(b!=null) web.restoreState(b); else web.loadUrl("https://"+HOST+"/index.html");
  }
  @Override protected void onActivityResult(int req,int res,Intent data){
    if(req==42&&fileCb!=null){ Uri[] r=null; if(res==RESULT_OK&&data!=null&&data.getData()!=null) r=new Uri[]{data.getData()}; fileCb.onReceiveValue(r); fileCb=null; }
  }
  @Override protected void onSaveInstanceState(Bundle o){ super.onSaveInstanceState(o); web.saveState(o); }
  @Override public void onBackPressed(){
    web.evaluateJavascript("(window.__back&&window.__back())?'1':'0'", new ValueCallback<String>(){ public void onReceiveValue(String v){
      if(v==null||!v.contains("1")) MainActivity.super.onBackPressed();
    }});
  }
  class Bridge {
    @JavascriptInterface public boolean saveFile(String name,String data){
      try{
        byte[] bytes=data.getBytes("UTF-8");
        if(Build.VERSION.SDK_INT>=29){
          ContentValues cv=new ContentValues();cv.put(MediaStore.MediaColumns.DISPLAY_NAME,name);cv.put(MediaStore.MediaColumns.MIME_TYPE,"application/json");cv.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS);
          Uri u=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,cv);
          OutputStream os=getContentResolver().openOutputStream(u);os.write(bytes);os.close();
        } else {
          File f=new File(getExternalFilesDir(null),name);FileOutputStream os=new FileOutputStream(f);os.write(bytes);os.close();
        }
        final String msg="\u062a\u0645 \u0627\u0644\u062d\u0641\u0638 \u0641\u064a \u0627\u0644\u062a\u0646\u0632\u064a\u0644\u0627\u062a: "+name;
        runOnUiThread(new Runnable(){public void run(){Toast.makeText(MainActivity.this,msg,Toast.LENGTH_LONG).show();}});
        return true;
      }catch(Exception e){ return false; }
    }
    @JavascriptInterface public void shareText(String text){
      Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,text);startActivity(Intent.createChooser(i,"Share"));
    }
    @JavascriptInterface public boolean isApp(){ return true; }
    @JavascriptInterface public void schedule(String json){
      try{
        org.json.JSONArray arr=new org.json.JSONArray(json);
        android.app.AlarmManager am=(android.app.AlarmManager)getSystemService(ALARM_SERVICE);
        for(int i=0;i<arr.length();i++){
          org.json.JSONObject o=arr.getJSONObject(i);
          Intent it=new Intent(MainActivity.this,NotifReceiver.class);
          it.putExtra("title",o.getString("title"));it.putExtra("text",o.getString("text"));it.putExtra("id",o.getInt("id"));
          android.app.PendingIntent pi=android.app.PendingIntent.getBroadcast(MainActivity.this,o.getInt("id"),it,android.app.PendingIntent.FLAG_UPDATE_CURRENT|android.app.PendingIntent.FLAG_IMMUTABLE);
          am.set(android.app.AlarmManager.RTC_WAKEUP,o.getLong("time"),pi);
        }
      }catch(Exception e){}
    }
  }
}
