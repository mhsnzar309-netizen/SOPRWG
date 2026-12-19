package net.soprwg;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.wireguard.android.backend.*;
import com.wireguard.config.Config;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Main extends Activity {
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    static final ExecutorService monitor=Executors.newSingleThreadExecutor();
    static volatile boolean up,busy,checking,cancel,exclude;
    static volatile long handshake,verifiedAt,verifyMs;
    static volatile boolean verifying;
    static volatile long rx,tx,since,serial;
    static volatile String status="برای شروع یک پروفایل وارد کنید",live="—";
    static GoBackend backend;
    static Vault vault;
    static JSONObject data;
    static JSONArray profiles;
    static int index;
    static final Set<String> selected=new TreeSet<>();
    static JSONObject active(){return profiles.optJSONObject(index);}
    static boolean xray(){return active()!=null&&active().has("out");}
    static synchronized void connected(boolean on){
        if(timer!=null)timer.cancel(false);
        if(on)timer=clock.scheduleWithFixedDelay(Main::sample,1,1,TimeUnit.SECONDS);
        if(!on&&up)try{
            JSONArray a=data.optJSONArray("sessions");
            if(a==null)data.put("sessions",a=new JSONArray());
            a.put(Profiles.obj("name",active().optString("name"),"date",new java.text.SimpleDateFormat("MM/dd HH:mm",Locale.US).format(new Date()),
                "duration",(SystemClock.elapsedRealtime()-since)/1000,"rx",rx,"tx",tx));
            if(a.length()>20)a.remove(0);
            save();
        }catch(Exception ignored){}
        serial++;handshake=verifiedAt=0;rx=tx=0;live="—";since=SystemClock.elapsedRealtime();
        up=on;status=on?"تونل فعال است":"اتصال قطع است";
    }
    static final Tunnel tunnel=new Tunnel(){
        public String getName(){return "SOPRWG";}
        public void onStateChange(State state){connected(state==State.UP);}
    };
    static void choose(int i)throws Exception{
        index=Math.max(0,Math.min(i,profiles.length()-1));
        data.put("index",index);
        selected.clear();exclude=false;
        if(active()!=null){
            JSONArray ids=active().optJSONArray("except");
            exclude=ids!=null&&ids.length()>0;
            if(!exclude)ids=active().optJSONArray("apps");
            if(ids!=null)for(int j=0;j<ids.length();j++)selected.add(ids.getString(j));
        }
    }
    static void save()throws Exception{
        data.put("profiles",profiles);
        vault.save(data);
    }
    interface Job{void run()throws Exception;}
    void update(Job job){
        if(busy||up||checking)return;
        try{job.run();save();render();}
        catch(Exception e){status="ذخیره‌سازی ناموفق بود";render();}
    }
    void task(String title,Job job){
        if(busy||up||checking)return;
        busy=true;status=title;render();
        worker.execute(()->{
            try{job.run();}
            catch(Exception|LinkageError e){status="عملیات ناموفق بود، فایل یا شبکه را بررسی کنید";}
            finally{busy=false;ui.post(this::render);}
        });
    }
    final Handler ui = new Handler(Looper.getMainLooper());
    final int[] colors = {0xff36f3ff, 0xffff79dc, 0xff52ffb2};
    int accent, palette;
    TextView state, totals, profile;
    Button power, load, routes;
    LinearLayout root;
    int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    GradientDrawable panel(int color,int edge,int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(1),edge);
        return g;
    }
    void add(View v,int height,int space) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(height));
        lp.topMargin = dp(space);
        root.addView(v,lp);
    }
    TextView label(String name,int size,int color,int height) {
        TextView t = new TextView(this);
        t.setGravity(Gravity.CENTER);
        t.setText(name);
        t.setTextSize(size);
        t.setTextColor(light&&color!=accent?0xff172046:color);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        add(t,height,4);
        return t;
    }
    Button button(String text,View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(light?0xff142346:Color.WHITE);
        b.setBackground(panel(light?0xffffffff:0xff171732,light?0xffc7d4ee:0xff43396a,16));
        b.setOnClickListener(action);
        add(b,54,10);
        return b;
    }
    boolean light,probeRunning;
    final JSONObject tcp=new JSONObject();
    Button probeButton,verify;
    TextView proof;
    Trend chart;
    Button launch,backupButton,findButton,sessionsButton,watch,servers,tests,refresh,manual,subscription,log;
    TextView protocol,latency;
    boolean ready;
    public void onCreate(Bundle b){
        super.onCreate(b);app=getApplicationContext();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        light=getPreferences(0).getBoolean("light",false);
        palette=getPreferences(0).getInt("color",0);
        try{
            if(data==null){
                vault=new Vault(this);
                data=vault.read();
                profiles=data.optJSONArray("profiles");
                if(profiles==null)profiles=new JSONArray();
                choose(data.optInt("index"));
                if(active()!=null)status="آمادهٔ اتصال";
            }
            ready=true;draw();
        }catch(Exception e){
            data=null;new AlertDialog.Builder(this).setMessage("خواندن مخزن امن ممکن نیست").setCancelable(false)
                .setPositiveButton("بستن",(d,w)->finish()).show();
        }
    }
    void draw() {
        accent = light?new int[]{0xff006982,0xffa21870,0xff006835}[palette]:colors[palette];
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                light?new int[]{0xfff0efff,0xfff9fbff,0xffdef5ff}:new int[]{0xff241640,0xff08091a,0xff0a1427}));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(24),dp(32),dp(24),dp(36));
        scroll.addView(root);
        scroll.setOnApplyWindowInsetsListener((v,w)->{
            Insets i = w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom);
            return w;
        });
        setContentView(scroll);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        add(logo,64,0);
        label("SOPRWG",26,Color.WHITE,44).setLetterSpacing(.19f);
        protocol=label("",12,accent,25);protocol.setLetterSpacing(.10f);
        state=label("",14,Color.WHITE,50);
        power=button("",v->toggle());
        totals=label("",16,accent,54);
        totals.setTextDirection(View.TEXT_DIRECTION_LTR);
        totals.setBackground(panel(light?0xffffffff:0xff0f1126,0xff323354,16));
        chart=new Trend(this,accent);add(chart,54,4);
        proof=label("",13,accent,58);
        verify=button("بررسی اینترنت  •  HTTPS",v->new AlertDialog.Builder(this)
            .setTitle("بررسی مسیر فعال")
            .setMessage(xray()?"درخواست HTTPS از هستهٔ فعال Xray به www.gstatic.com فرستاده می‌شود.":"درخواست HTTPS فقط با شبکهٔ VPN به www.gstatic.com ارسال می‌شود. در حالت انتخابی، SOPRWG باید به تونل دسترسی داشته باشد.")
            .setPositiveButton("بررسی",(d,i)->verifyNow()).setNegativeButton("لغو",null).show());
        probeButton=button("تست مقصد TCP از تونل",v->input("IP مقصد • پورت ۴۴۳","",this::probe));
        launch=button("اجرای بازی یا برنامه",v->games());
        latency=label("",13,0xffcccbef,32);
        servers=button("",v->list());
        findButton=button("جست‌وجو در سرورها",v->search());
        routes=button("",v->routeMenu());
        tests=button("تست کیفیت و انتخاب بهترین سرور",v->quality());
        watch=button("",v->update(()->{
            boolean enable=!active().optBoolean("monitor");
            if(enable&&Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
            active().put("monitor",enable);
        }));
        backupButton=button("سرور جایگزین",v->backup());
        sessionsButton=button("تاریخچهٔ اتصال و مصرف",v->sessions());
        log=button("تاریخچه و گزارش شبکه",v->history());
        label("PROFILES   /   IMPORT",12,accent,38);
        load=button("ورود فایل  •  CONF / JSON / TXT",v->startActivityForResult(
            new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),1));
        manual=button("ورود متن کانفیگ یا لینک",v->input("WireGuard / Xray","",s->importText(s,null)));
        subscription=button("افزودن اشتراک HTTPS",v->input("HTTPS • نشانی اشتراک","",this::download));
        refresh=button("به‌روزرسانی اشتراک انتخابی",v->download(active().optString("source")));
        button(light?"تم سایبرپانک":"تم روشن",v->{
            light=!light;getPreferences(0).edit().putBoolean("light",light).apply();draw();
        });
        button("تغییر رنگ نئون   ◈",v->{
            palette=(palette+1)%colors.length;
            getPreferences(0).edit().putInt("color",palette).apply();
            draw();
        }).setTextColor(accent);
        button("بررسی نسخه‌های جدید در GitHub",v->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/mhsnzar309-netizen/SOPRWG/releases")));}catch(Exception ignored){}
        });
        button("تنظیمات VPN اندروید",v->{
            try{startActivity(new Intent(android.provider.Settings.ACTION_VPN_SETTINGS));}
            catch(Exception ignored){toast("تنظیمات VPN را در گوشی باز کنید");}
        });
        label("ANDROID KEYSTORE   /   AES • GCM",11,0xffa7a4c4,48);
        render();
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    String bytes(long n){return android.text.format.Formatter.formatShortFileSize(this,n);}
    void render(){
        if(!ready||isDestroyed())return;
        state.setText(status);
        verify.setVisibility(up&&!busy?View.VISIBLE:View.GONE);
        verify.setEnabled(!verifying);
        proof.setVisibility(up?View.VISIBLE:View.GONE);
        if(up){
            String peer=xray()?"Xray":handshake==0?"منتظر پاسخ WireGuard":"آخرین هندشیک  "+Math.max(0,(System.currentTimeMillis()-handshake)/1000)+" ثانیه قبل";
            proof.setText(peer+"\n"+(verifying?"در حال بررسی…":verifiedAt==0?"اینترنت هنوز تأیید نشده":"پاسخ HTTPS  •  "+verifyMs+" ms  •  "+((SystemClock.elapsedRealtime()-verifiedAt)/1000)+" ثانیه قبل"));
        }
        probeButton.setVisibility(up&&!busy&&!xray()?View.VISIBLE:View.GONE);
        launch.setVisibility(up&&!busy?View.VISIBLE:View.GONE);
        chart.setVisibility(up?View.VISIBLE:View.GONE);
        power.setEnabled(!busy&&!checking&&active()!=null);
        power.setText(up?"قطع اتصال":"اتصال");
        power.setTextColor(light&&!up?Color.WHITE:0xff07071a);
        power.setBackground(panel(up?0xffff7696:accent,Color.WHITE,26));
        power.setAlpha(power.isEnabled()?1f:.45f);
        totals.setText("↓  "+bytes(rx)+"       ↑  "+bytes(tx));
        latency.setText(up?android.text.format.DateUtils.formatElapsedTime((SystemClock.elapsedRealtime()-since)/1000)+"   •   "+live:"OFFLINE");
        for(Button b:new Button[]{servers,load,manual,subscription,routes,findButton,backupButton,sessionsButton,watch,tests,log,refresh}){
            boolean enabled=!busy&&!up&&!checking;
            if(b==tests&&checking)enabled=true;
            b.setEnabled(enabled);b.setAlpha(enabled?1f:.55f);
        }
        if(busy||checking){if(checking)tests.setText("لغو تست‌ها");return;}
        boolean any=active()!=null;
        protocol.setText(!any?"WIREGUARD   /   XRAY":xray()?"XRAY   /   "+active().optJSONObject("out").optString("protocol").toUpperCase(Locale.ROOT):"WIREGUARD");
        servers.setText(any?"◈  "+active().optString("name")+"   •   "+profiles.length():"هنوز سروری ندارید");
        servers.setSingleLine(true);servers.setEllipsize(android.text.TextUtils.TruncateAt.END);
        routes.setText(selected.isEmpty()?"بازی‌ها و برنامه‌ها  •  همه":(exclude?"استثناها  •  ":"فقط انتخابی  •  ")+selected.size());
        for(View b:new View[]{servers,routes,findButton,backupButton,watch,tests,log})b.setVisibility(any?View.VISIBLE:View.GONE);
        refresh.setVisibility(any&&active().has("source")?View.VISIBLE:View.GONE);
        if(any)watch.setText((active().optBoolean("monitor")?"✓  ":"○  ")+"هشدار تأخیر  •  "+(xray()?"HTTPS / gstatic.com":"ICMP")+"  •  12s");
        tests.setText(checking?"لغو تست‌ها":"تست کیفیت و انتخاب بهترین سرور");
    }
    interface Input{void accept(String text);}
    void input(String title,String value,Input action){
        EditText text=new EditText(this);
        text.setText(value);text.setMaxLines(8);text.setTextDirection(View.TEXT_DIRECTION_LTR);
        text.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(text).setNegativeButton("لغو",null)
            .setPositiveButton("تأیید",(a,w)->{String s=text.getText().toString().trim();if(!s.isEmpty())action.accept(s);}).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
    }
    public boolean onKeyShortcut(int key,KeyEvent e){
        if(e.isCtrlPressed()&&!busy&&!checking){
            if(key==KeyEvent.KEYCODE_G&&active()!=null){toggle();return true;}
            if(!up&&key==KeyEvent.KEYCODE_F){search();return true;}
        }
        return super.onKeyShortcut(key,e);
    }
    void list(){
        String[] names=new String[profiles.length()];
        for(int i=0;i<names.length;i++){
            JSONObject p=profiles.optJSONObject(i);
            names[i]=(i==index?"●  ":"")+(p.has("wg")?"WG   ":"XR   ")+p.optString("name");
        }
        new AlertDialog.Builder(this).setTitle("سرورها").setItems(names,(d,i)->update(()->{choose(i);status="آمادهٔ اتصال";}))
            .setNeutralButton("تغییر نام فعلی",(d,w)->input("نام سرور",active().optString("name"),s->update(()->active().put("name",Profiles.clean(s)))))
            .setNegativeButton("حذف فعلی",(d,w)->new AlertDialog.Builder(this).setMessage("پروفایل انتخابی حذف شود؟")
                .setNegativeButton("لغو",null).setPositiveButton("حذف",(a,k)->update(()->{
                    profiles.remove(index);choose(index);status="پروفایل حذف شد";
                })).show()).show();
    }
    void routeMenu(){
        new AlertDialog.Builder(this).setTitle("مسیریابی این پروفایل").setItems(new String[]{
            "فقط انتخابی","همه به‌جز انتخابی","شناسایی بازی‌ها و انتخاب از فهرست","همهٔ برنامه‌ها"},(d,i)->{
                if(i==3)storeRoutes(false,new TreeSet<>());
                else pick(i==1,i==2);
            }).show();
    }
    void storeRoutes(boolean except,Set<String> ids){
        update(()->{
            active().put("apps",new JSONArray()).put("except",new JSONArray()).put(except?"except":"apps",new JSONArray(ids));
            choose(index);
        });
    }
    @SuppressWarnings("deprecation")
    void pick(boolean except,boolean games){
        PackageManager pm=getPackageManager();
        Map<String,String> labels=new TreeMap<>();
        boolean keep=exclude==except;
        if(keep&&!games)for(String id:selected)labels.put(id,id);
        for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
            ApplicationInfo a=r.activityInfo.applicationInfo;
            boolean game=a.category==ApplicationInfo.CATEGORY_GAME||(a.flags&ApplicationInfo.FLAG_IS_GAME)!=0;
            if((!games||game)&&(!a.packageName.equals(getPackageName())||!xray()))
                labels.put(a.packageName,(game?"🎮  ":"")+r.loadLabel(pm)+"\n"+a.packageName);
        }
        if(labels.isEmpty()){toast("موردی پیدا نشد، از فهرست کامل استفاده کنید");return;}
        String[] keys=labels.keySet().toArray(new String[0]);
        boolean[] flags=new boolean[keys.length];
        for(int i=0;i<keys.length;i++)flags[i]=keep&&selected.contains(keys[i]);
        new AlertDialog.Builder(this).setTitle(games?"بازی‌های شناسایی‌شده":except?"استثناها":"فقط برنامه‌های انتخابی")
            .setMultiChoiceItems(labels.values().toArray(new String[0]),flags,(d,i,on)->flags[i]=on)
            .setNegativeButton("لغو",null).setPositiveButton("ذخیره",(d,w)->{
                Set<String> ids=new TreeSet<>();
                for(int i=0;i<keys.length;i++)if(flags[i])ids.add(keys[i]);
                if(ids.isEmpty()){toast("برای مسیر همگانی گزینهٔ همه را انتخاب کنید");return;}
                storeRoutes(except,ids);
            }).show();
    }
    String read(InputStream stream)throws Exception{
        try(InputStream in=stream;ByteArrayOutputStream buf=new ByteArrayOutputStream()){
            byte[] chunk=new byte[8192];
            for(int n;(n=in.read(chunk))!=-1;){
                if(buf.size()+n>1048576)throw new IOException();
                buf.write(chunk,0,n);
            }
            return new String(buf.toByteArray(),UTF_8);
        }
    }
    void importText(String text,String source){task("در حال ورود…",()->accept(text,source));}
    void accept(String text,String source)throws Exception{
        List<JSONObject> items=Profiles.parse(text);
        JSONArray result=new JSONArray();
        Map<String,JSONObject> old=new HashMap<>();
        for(int i=0;i<profiles.length();i++){
            JSONObject p=profiles.getJSONObject(i);
            if(source!=null&&source.equals(p.optString("source")))old.put(p.optString("name"),p);
            else result.put(p);
        }
        int first=result.length();
        if(first+items.size()>300)throw new IOException();
        for(JSONObject p:items){
            if(source!=null){
                if(p.has("wg"))throw new IOException();
                p.put("source",source);
                JSONObject prev=old.get(p.optString("name"));
                if(prev!=null)for(String key:new String[]{"apps","except","history"})p.put(key,prev.opt(key));
            }
            result.put(p);
        }
        profiles=result;choose(first);save();
        status=items.size()+" پروفایل وارد شد، مسیرها را بررسی کنید";
    }
    void download(String url){
        task("دریافت اشتراک…",()->{
            URL u=java.net.URI.create(url).toURL();
            if(!"https".equals(u.getProtocol())||u.getUserInfo()!=null)throw new IOException();
            HttpsURLConnection c=(HttpsURLConnection)u.openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(15000);
            c.setUseCaches(false);
            try{
                if(c.getResponseCode()!=200)throw new IOException();
                accept(read(c.getInputStream()),url);
            }finally{c.disconnect();}
        });
    }
    protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if(result!=RESULT_OK){status="عملیات لغو شد";return;}
        if(request==2){change();return;}
        if(request==1&&intent!=null&&intent.getData()!=null)
            task("خواندن فایل…",()->accept(read(getContentResolver().openInputStream(intent.getData())),null));
    }
    void search(){
        EditText query=new EditText(this);
        query.setHint("نام، گروه یا پروتکل");
        ListView list=new ListView(this);
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);box.addView(query);box.addView(list);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("جست‌وجوی سرور").setView(box).create();
        List<Integer> ids=new ArrayList<>();
        Runnable filter=()->{
            ids.clear();
            ArrayList<String> names=new ArrayList<>();
            for(int i=0;i<profiles.length();i++){
                JSONObject p=profiles.optJSONObject(i);
                String label=(p.has("wg")?"WireGuard":p.optJSONObject("out").optString("protocol"))+"  •  "+
                    p.optString("name")+(p.has("source")?"  /  "+Uri.parse(p.optString("source")).getHost():"");
                if(label.toLowerCase(Locale.ROOT).contains(query.getText().toString().toLowerCase(Locale.ROOT))){
                    names.add(label);ids.add(i);
                }
            }
            list.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,names));
        };
        query.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable e){filter.run();}
        });
        list.setOnItemClickListener((v,row,i,id)->{update(()->choose(ids.get(i)));dialog.dismiss();});
        filter.run();dialog.show();
    }
    void games(){
        PackageManager pm=getPackageManager();
        List<Intent> intents=new ArrayList<>();
        List<String> names=new ArrayList<>();
        for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
            ApplicationInfo a=r.activityInfo.applicationInfo;
            boolean chosen=selected.isEmpty()||selected.contains(a.packageName)!=exclude;
            if(!chosen||a.packageName.equals(getPackageName()))continue;
            if((selected.isEmpty()||exclude)&&a.category!=ApplicationInfo.CATEGORY_GAME)continue;
            Intent launch=pm.getLaunchIntentForPackage(a.packageName);
            if(launch!=null){names.add(r.loadLabel(pm).toString());intents.add(launch);}
        }
        if(names.isEmpty()){toast("بازی شناسایی نشد");return;}
        new AlertDialog.Builder(this).setTitle("اجرای بازی یا برنامه").setItems(names.toArray(new String[0]),(d,i)->{
            if(up)try{startActivity(intents.get(i));}catch(Exception e){toast("برنامه در دسترس نیست");}
        }).show();
    }
    void sessions(){
        StringBuilder text=new StringBuilder();
        JSONArray a=data.optJSONArray("sessions");
        if(a!=null)for(int i=a.length()-1;i>=0;i--){
            JSONObject s=a.optJSONObject(i);
            text.append(s.optString("name")).append("   ").append(s.optString("date")).append("\n")
                .append(android.text.format.DateUtils.formatElapsedTime(s.optLong("duration"))).append("    ↓ ")
                .append(bytes(s.optLong("rx"))).append("    ↑ ").append(bytes(s.optLong("tx"))).append("\n\n");
        }
        new AlertDialog.Builder(this).setTitle("۲۰ اتصال اخیر").setMessage(text.length()==0?"هنوز اتصالی ثبت نشده":text.toString())
            .setPositiveButton("بستن",null).setNegativeButton("پاک کردن",(d,w)->update(()->data.remove("sessions"))).show();
    }
    void backup(){
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();
        names.add("بدون جایگزین");ids.add(-1);
        for(int i=0;i<profiles.length();i++)if(i!=index&&profiles.optJSONObject(i).has("wg")==active().has("wg")){
            names.add(profiles.optJSONObject(i).optString("name"));ids.add(i);
        }
        new AlertDialog.Builder(this).setTitle("جایگزین در خطای راه‌اندازی • با مسیرهای خودش")
            .setItems(names.toArray(new String[0]),(d,i)->update(()->{
                if(i==0){active().remove("fallback");return;}
                JSONObject target=profiles.getJSONObject(ids.get(i));
                if(!target.has("uid"))target.put("uid",UUID.randomUUID().toString());
                active().put("fallback",target.getString("uid"));
                status="جایگزین  •  "+names.get(i);
            })).show();
    }
    static volatile boolean retrying;
    static void failed(){
        String fallback=active().optString("fallback");
        if(!retrying&&!fallback.isEmpty()&&!up){
            for(int i=0;i<profiles.length();i++)if(fallback.equals(profiles.optJSONObject(i).optString("uid"))){
                final int target=i;
                retrying=true;
                new Handler(Looper.getMainLooper()).post(()->{
                    busy=false;
                    try{
                        if(foreground==null||VpnService.prepare(foreground)!=null)throw new IOException();
                        choose(target);save();foreground.toast("استفاده از سرور جایگزین");foreground.change();
                    }catch(Exception e){status="جایگزین در دسترس نیست";}
                });
                return;
            }
        }
        busy=false;
    }
    static Main foreground;
    static Context app;
    static ScheduledFuture<?> timer;
    static final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor();
    static void alert(){
        NotificationManager nm=app.getSystemService(NotificationManager.class);
        if(nm.areNotificationsEnabled()){
            nm.createNotificationChannel(new NotificationChannel("quality","کیفیت اتصال",NotificationManager.IMPORTANCE_DEFAULT));
            nm.notify(42,new Notification.Builder(app,"quality").setSmallIcon(R.drawable.logo)
                .setContentTitle("SOPRWG").setContentText("تأخیر بالا در سه تست متوالی").setAutoCancel(true).build());
        }else if(foreground!=null)foreground.toast("تأخیر بالا در سه تست متوالی");
    }
    void verifyNow(){
        if(!up||busy||verifying)return;
        long session=serial;
        boolean xr=xray();
        verifying=true;verifiedAt=0;render();
        monitor.execute(()->{
            String msg;
            try{
                if(!up||session!=serial)return;
                long ms=Verify.test(app,xr);
                if(ms<0)throw new IOException();
                if(up&&session==serial){
                    verifyMs=ms;verifiedAt=SystemClock.elapsedRealtime();
                }
                msg="پاسخ HTTPS دریافت شد";
            }catch(Verify.NoRoute e){msg="مسیر کامل VPN برای خود برنامه در دسترس نیست. از تست مقصد یا زمان هندشیک استفاده کنید.";}
            catch(Exception e){msg="پاسخ معتبر دریافت نشد، سرور یا مقصد تست ممکن است در دسترس نباشد";}
            finally{verifying=false;}
            String result=msg;
            ui.post(()->{if(session==serial&&up){status=result;render();}});
        });
    }
    void probe(String ip){
        if(!up||xray()||probeRunning)return;
        long session=serial;
        probeRunning=true;
        monitor.execute(()->{
            String result;
            try{
                java.net.InetAddress address=InetAddresses.parseNumericAddress(ip);
                ConnectivityManager cm=getSystemService(ConnectivityManager.class);
                Network net=cm.getActiveNetwork();
                NetworkCapabilities caps=cm.getNetworkCapabilities(net);
                LinkProperties props=cm.getLinkProperties(net);
                if(caps==null||!caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)||props==null||
                    props.getRoutes().stream().noneMatch(r->r.matches(address)))throw new IOException();
                double[] times=new double[5];
                for(int i=0;i<times.length;i++){
                    if(session!=serial||!up)throw new IOException();
                    long start=SystemClock.elapsedRealtime();
                    try(java.net.Socket socket=net.getSocketFactory().createSocket()){
                        socket.connect(new java.net.InetSocketAddress(address,443),1800);
                        times[i]=SystemClock.elapsedRealtime()-start;
                    }catch(IOException ex){times[i]=-1;}
                }
                Quality.record(tcp,times);
                result=Quality.history(tcp);
            }catch(Exception e){result="نشانی معتبر و دسترسی خود SOPRWG به مسیر VPN لازم است";}
            String display=result;
            ui.post(()->{
                probeRunning=false;
                if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("TCP 443   •   زمان، نوسان و درصد خطا")
                    .setMessage(display).setPositiveButton("بستن",null).show();
            });
        });
    }
    void quality(){
        if(checking){cancel=true;status="در حال توقف…";return;}
        new AlertDialog.Builder(this).setTitle(xray()?"تست HTTPS از هر پراکسی به www.gstatic.com انجام می‌شود.":"برای هر سرور سه پینگ ICMP ارسال می‌شود. عدم پاسخ الزاماً به معنی قطع بودن نیست.")
            .setItems(new String[]{"فقط سرور فعلی","همهٔ سرورهای این هسته","تست و انتخاب خودکار"},(d,i)->rank(i)).show();
    }
    void rank(int mode){
        checking=true;cancel=false;render();
        boolean xr=xray();
        worker.execute(()->{
            try{
                if(xr)XService.init(this);
                double best=Double.POSITIVE_INFINITY;int winner=-1;
                for(int i=0;i<profiles.length()&&!cancel;i++){
                    JSONObject p=profiles.getJSONObject(i);
                    if(p.has("out")!=xr||(mode==0&&index!=i))continue;
                    status="تست  "+(i+1)+" / "+profiles.length()+"  •  "+p.optString("name");
                    double score=Quality.test(p);
                    if(score<best){best=score;winner=i;}
                }
                if(!cancel&&mode==2&&winner>=0)choose(winner);
                save();
                status=cancel?"متوقف شد":winner<0?"پاسخی دریافت نشد":"بهترین نتیجه  •  "+profiles.getJSONObject(winner).optString("name");
            }catch(Exception|LinkageError e){status="سنجش کامل نشد";}
            finally{checking=false;ui.post(this::render);}
        });
    }
    void history(){
        StringBuilder text=new StringBuilder("زمان  •  میانگین  •  نوسان  •  درصد ناموفق\n");
        for(int i=0;i<profiles.length();i++){
            JSONObject p=profiles.optJSONObject(i);
            String h=Quality.history(p);
            if(!h.isEmpty())text.append("\n").append(i+1).append("   ").append(p.optString("name")).append(p.has("wg")?"  ICMP":"  HTTPS").append("\n").append(h);
        }
        new AlertDialog.Builder(this).setTitle("۸ تست اخیر هر سرور").setMessage(text.toString())
            .setPositiveButton("بستن",null).setNeutralButton("اشتراک بدون نام",(d,w)->{
                StringBuilder report=new StringBuilder("SOPRWG\n");
                for(int i=0;i<profiles.length();i++)report.append("#").append(i+1).append("\n").append(Quality.history(profiles.optJSONObject(i)));
                startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report.toString()),null));
            }).show();
    }
    void toggle(){
        retrying=false;
        if(!up){
            Intent ask=VpnService.prepare(this);
            if(ask!=null){startActivityForResult(ask,2);return;}
        }
        change();
    }
    void change(){
        if(busy||checking||active()==null)return;
        busy=true;status="در حال پردازش…";render();
        if(xray()){
            try{
                if(up)XService.current.end();
                else startForegroundService(new Intent(this,XService.class));
            }catch(Exception e){busy=false;status="مجوز VPN را بررسی کنید";}
            return;
        }
        boolean connect=!up;
        worker.execute(()->{
            try{
                if(backend==null)backend=new GoBackend(getApplicationContext());
                Config cfg=null;
                if(connect){
                    String source=active().getString("wg").replaceAll("(?m)^(Included|Excluded)Applications = .*\\n?","");
                    if(!selected.isEmpty())source=source.replace("[Interface]","[Interface]\n"+(exclude?"Excluded":"Included")+"Applications = "+String.join(", ",selected));
                    cfg=Profiles.wg(source);
                }
                backend.setState(tunnel,connect?Tunnel.State.UP:Tunnel.State.DOWN,cfg);
                busy=false;
            }catch(Exception|LinkageError e){
                status="مجوز، کانفیگ و برنامه‌های انتخابی را بررسی کنید";
                if(connect)failed();else busy=false;
            }
        });
    }
    static volatile boolean sampling,measuring;
    static long nextProbe,nextAlert,lastSession;
    static int slow;
    static void sample(){
        if(!up||busy)return;
        if(!sampling){
            sampling=true;
            worker.execute(()->{
                try{
                    if(!up)return;
                    if(XService.current!=null)XService.current.counters();
                    else if(backend!=null){
                        Statistics s=backend.getStatistics(tunnel);rx=s.totalRx();tx=s.totalTx();
                        for(com.wireguard.crypto.Key k:s.peers()){
                            Statistics.PeerStats peer=s.peer(k);
                            if(peer!=null)handshake=Math.max(handshake,peer.latestHandshakeEpochMillis());
                        }
                    }
                }catch(Exception ignored){}finally{sampling=false;}
            });
        }
        long now=SystemClock.elapsedRealtime();
        if(lastSession!=serial){lastSession=serial;slow=0;nextProbe=0;}
        if(now<nextProbe||measuring)return;
        long session=serial;
        JSONObject p=active();
        if(!p.optBoolean("monitor"))return;
        measuring=true;nextProbe=now+12000;
        monitor.execute(()->{
            try{
                double ms=p.has("wg")?Quality.ping(p.getString("host")):XService.core.measureDelay("https://www.gstatic.com/generate_204");
                if(session!=serial||!up)return;
                live=(p.has("wg")?"ICMP  ":"HTTPS  ")+(ms<0?"—":Math.round(ms)+" ms");
                slow=ms>=150?slow+1:0;
                if(slow>=3&&now>=nextAlert){
                    nextAlert=now+300000;
                    new Handler(Looper.getMainLooper()).post(()->{if(up&&session==serial)alert();});
                }
            }catch(Exception ignored){live="—";slow=0;}finally{measuring=false;}
        });
    }
    final Runnable tick=new Runnable(){
        public void run(){chart.sample(rx,tx);render();ui.postDelayed(this,1000);}
    };
    protected void onResume(){super.onResume();foreground=this;if(ready)ui.post(tick);}
    protected void onPause(){foreground=null;ui.removeCallbacks(tick);super.onPause();}
}
