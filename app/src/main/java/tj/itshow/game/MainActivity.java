package tj.itshow.game;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import android.webkit.*;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import java.net.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

public class MainActivity extends Activity {
 private LinearLayout root;
 private EditText address;
 private TextView status;
 private Button search;
 private WebView web;
 private String origin, role;
 private int generation;
 private final int gold=0xffffdc86, bg=0xff0b142a, white=0xfff0f4ff;
 @Override public void onCreate(Bundle b) { super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); home(); }
 private void applyInsets(View view){
  if(android.os.Build.VERSION.SDK_INT>=35){view.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);return insets;});view.requestApplyInsets();}
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private void home(){ generation++; if(web!=null){web.stopLoading();web.destroy();web=null;} origin=null;
  ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(bg);
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(24),dp(50),dp(24),dp(24));scroll.addView(root);setContentView(scroll); applyInsets(scroll);
  text("IT — Поле чудес",30,gold);text("Локальная игра • V11",15,white);text("Подключитесь к Wi-Fi главного компьютера. Интернет не нужен.",16,white);
  address=new EditText(this);address.setSingleLine(true);address.setTextColor(white);address.setHintTextColor(0xffa0b4cd);address.setHint("IP компьютера: 192.168.1.100");address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);address.setText(getPreferences(0).getString("address",""));root.addView(address);
  search=button("Найти компьютер по Wi-Fi",v->discover());status=text("Выберите поиск или введите адрес вручную.",14,white);
  text("Выберите роль",20,gold);button("Ведущий",v->connect("host"));button("Участник",v->connect("player"));
  root.post(()->{if(web==null&&!isFinishing()&&search.isEnabled())discover();});
 }
 private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(8),0,dp(10));root.addView(t);return t;}
 private Button button(String s,View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(17);b.setTextColor(bg);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(gold));b.setOnClickListener(l);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(56));p.topMargin=dp(9);root.addView(b,p);return b;}
 private static boolean local(String ip){String[] a=ip.split("\\.",-1);if(a.length!=4)return false;try{int[] n=new int[4];for(int i=0;i<4;i++){if(!a[i].matches("0|[1-9][0-9]{0,2}"))return false;n[i]=Integer.parseInt(a[i]);if(n[i]>255)return false;}return n[0]==10||(n[0]==172&&n[1]>=16&&n[1]<=31)||(n[0]==192&&n[1]==168);}catch(Exception e){return false;}}
 private String validate(String s){String[] a=s.trim().split(":",-1);if(a.length>2||!local(a[0]))return null;int p=3000;try{if(a.length==2)p=Integer.parseInt(a[1]);}catch(Exception e){return null;}return p>0&&p<=65535?a[0]+":"+p:null;}
 private void connect(String r){String dest=validate(address.getText().toString());if(dest==null){status.setText("Введите локальный IPv4-адрес компьютера (и порт, если он отличается от 3000).");return;}generation++;getPreferences(0).edit().putString("address",dest).apply();origin="http://"+dest;role=r;
  LinearLayout frame=new LinearLayout(this);frame.setOrientation(1);frame.setBackgroundColor(bg);Button back=new Button(this);back.setText("← Выбор роли / сервера");back.setAllCaps(false);back.setOnClickListener(v->home());frame.addView(back);web=new WebView(this);frame.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(frame); applyInsets(frame);
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setJavaScriptCanOpenWindowsAutomatically(false);settings.setSupportMultipleWindows(false);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  android.webkit.CookieManager.getInstance().setAcceptCookie(true);android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);web.setWebChromeClient(new WebChromeClient());
  web.setWebViewClient(new WebViewClient(){private boolean allowed(Uri u){return origin!=null&&"http".equals(u.getScheme())&&u.getUserInfo()==null&&origin.equals("http://"+u.getAuthority());}
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest q){return !allowed(q.getUrl());}
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest q){return allowed(q.getUrl())?null:new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));}
   @Override public void onReceivedError(WebView v,WebResourceRequest q,WebResourceError e){if(q.isForMainFrame())Toast.makeText(MainActivity.this,"Нет связи с компьютером. Проверьте Wi-Fi и адрес.",Toast.LENGTH_LONG).show();}
  });web.loadUrl(origin+"/"+role);
 }
 private void discover(){final int g=++generation;search.setEnabled(false);status.setText("Поиск в локальной сети…");new Thread(()->{TreeSet<String> found=new TreeSet<>();try(DatagramSocket sock=new DatagramSocket()){
   ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);for(Network n:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(n);if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){n.bindSocket(sock);break;}}
   sock.setBroadcast(true);sock.setSoTimeout(350);byte[] bytes=new byte[16];new SecureRandom().nextBytes(bytes);StringBuilder sb=new StringBuilder();for(byte b:bytes)sb.append(String.format(Locale.ROOT,"%02x",b&255));String nonce=sb.toString();byte[] msg=("ITSHOW_DISCOVER_V11 "+nonce).getBytes(StandardCharsets.US_ASCII);
   Set<InetAddress> targets=new HashSet<>();targets.add(InetAddress.getByName("255.255.255.255"));Enumeration<NetworkInterface> interfaces=NetworkInterface.getNetworkInterfaces();while(interfaces.hasMoreElements()){NetworkInterface ni=interfaces.nextElement();if(ni.isUp())for(InterfaceAddress ia:ni.getInterfaceAddresses())if(ia.getBroadcast()!=null&&ia.getAddress() instanceof Inet4Address&&local(ia.getAddress().getHostAddress()))targets.add(ia.getBroadcast());}
   long end=android.os.SystemClock.elapsedRealtime()+2600;for(int attempt=0;attempt<3;attempt++){for(InetAddress target:targets)try{sock.send(new DatagramPacket(msg,msg.length,target,3001));}catch(Exception ignored){}long until=Math.min(end,android.os.SystemClock.elapsedRealtime()+750);while(android.os.SystemClock.elapsedRealtime()<until){try{byte[] buf=new byte[128];DatagramPacket pkt=new DatagramPacket(buf,buf.length);sock.receive(pkt);String s=new String(buf,0,pkt.getLength(),StandardCharsets.US_ASCII);String[] a=s.split(" ");String ip=pkt.getAddress().getHostAddress();if(a.length==3&&a[0].equals("ITSHOW_V11")&&a[1].equals(nonce)){String dest=validate(ip+":"+a[2]);if(dest!=null)found.add(dest);}}catch(SocketTimeoutException ignored){}}}
  }catch(Exception ignored){}runOnUiThread(()->{if(g!=generation||isFinishing())return;search.setEnabled(true);if(found.isEmpty()){status.setText("Сервер не найден. Введите IP вручную. Проверьте Wi-Fi и доступ к локальной сети.");}else if(found.size()==1){address.setText(found.first());status.setText("Компьютер найден. Выберите роль.");}else{String[] values=found.toArray(new String[0]);new android.app.AlertDialog.Builder(this).setTitle("Выберите свой компьютер").setItems(values,(d,i)->{address.setText(values[i]);status.setText("Выберите роль.");}).show();}});}).start();}
 @Override public void onBackPressed(){if(web!=null)home();else super.onBackPressed();}
 @Override protected void onDestroy(){generation++;if(web!=null)web.destroy();super.onDestroy();}
}
