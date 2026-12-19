package net.soprwg;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.VpnService;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.wireguard.android.backend.*;
import com.wireguard.config.Config;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class Main extends Activity {
    static final ExecutorService worker = Executors.newSingleThreadExecutor();
    static volatile boolean up, busy;
    static volatile String status = "برای شروع، فایل کانفیگ را وارد کنید";
    static volatile String traffic = "↓  0 B       ↑  0 B";
    static GoBackend backend;
    static Config config;
    static final Set<String> selected = new TreeSet<>();
    static final Tunnel tunnel = new Tunnel() {
        public String getName() { return "SOPRWG"; }
        public void onStateChange(State state) {
            up = state == State.UP;
            status = up ? "تونل فعال است" : "اتصال قطع است";
            if (!up) traffic = "↓  0 B       ↑  0 B";
        }
    };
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
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        add(t,height,4);
        return t;
    }
    Button button(String text,View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setBackground(panel(0xff171732,0xff43396a,16));
        b.setOnClickListener(action);
        add(b,54,10);
        return b;
    }
    public void onCreate(Bundle b) {
        super.onCreate(b);
        palette = getPreferences(0).getInt("color",0);
        draw();
    }
    void draw() {
        accent = colors[palette];
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff241640,0xff08091a,0xff0a1427}));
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
        add(logo,84,0);
        label("SOPRWG",26,Color.WHITE,44).setLetterSpacing(.19f);
        label("WIREGUARD   /   ANDROID",12,accent,24).setLetterSpacing(.12f);
        state = label("",15,Color.WHITE,62);
        power = button("",v->toggle());
        totals = label("",17,accent,62);
        totals.setTextDirection(View.TEXT_DIRECTION_LTR);
        totals.setBackground(panel(0xff0f1126,0xff323354,16));
        profile = label("",13,0xffc7c9f3,48);
        load = button("ورود فایل WireGuard",v->startActivityForResult(
            new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),1));
        routes = button("",v->pick());
        button("تغییر رنگ نئون   ◈",v->{
            palette = (palette+1)%colors.length;
            getPreferences(0).edit().putInt("color",palette).apply();
            draw();
        }).setTextColor(accent);
        label("کانفیگ فقط در حافظهٔ فرایند نگه داشته می‌شود",12,0xffb3afd1,42);
        render();
    }
    void render() {
        state.setText(busy ? "در حال پردازش…" : status);
        totals.setText(traffic);
        power.setEnabled(!busy && config!=null);
        power.setText(up?"قطع اتصال":"اتصال");
        power.setTextColor(0xff07071a);
        power.setBackground(panel(up?0xffff7696:accent,Color.WHITE,26));
        power.setAlpha(power.isEnabled()?1f:.45f);
        profile.setText(config==null?"پروفایلی انتخاب نشده":config.getPeers().size()+"  •  Peer  /  WireGuard");
        load.setEnabled(!busy&&!up);
        routes.setEnabled(!busy&&!up&&config!=null);
        routes.setAlpha(routes.isEnabled()?1f:.5f);
        boolean excluded=config!=null&&!config.getInterface().getExcludedApplications().isEmpty();
        routes.setText(excluded?"استثناهای فایل فعال‌اند":selected.isEmpty()?"مسیریابی  •  همهٔ برنامه‌ها":"برنامه‌های انتخابی  •  "+selected.size());
    }
    void pick() {
        if (!config.getInterface().getExcludedApplications().isEmpty()) {
            new AlertDialog.Builder(this).setTitle("استثناهای کانفیگ")
                .setMessage(String.join("\n",config.getInterface().getExcludedApplications()))
                .setPositiveButton("بستن",null).show();
            return;
        }
        PackageManager pm=getPackageManager();
        Map<String,String> labels=new TreeMap<>();
        for(String id:selected) labels.put(id,id);
        for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)) {
            String id=r.activityInfo.packageName;
            if(!id.equals(getPackageName())) labels.put(id,r.loadLabel(pm)+"\n"+id);
        }
        String[] keys=labels.keySet().toArray(new String[0]);
        boolean[] flags=new boolean[keys.length];
        for(int i=0;i<keys.length;i++)flags[i]=selected.contains(keys[i]);
        new AlertDialog.Builder(this).setTitle("فقط موارد انتخابی • خالی یعنی همه")
            .setMultiChoiceItems(labels.values().toArray(new String[0]),flags,(d,i,on)->flags[i]=on)
            .setNegativeButton("لغو",null).setPositiveButton("ذخیره",(d,w)->{
                selected.clear();
                for(int i=0;i<keys.length;i++)if(flags[i])selected.add(keys[i]);
                render();
            }).show();
    }
    void toggle() {
        if(!up) {
            Intent ask=VpnService.prepare(this);
            if(ask!=null){ startActivityForResult(ask,2); return; }
        }
        change();
    }
    void change() {
        if(busy||config==null)return;
        busy=true;
        render();
        boolean connect=!up;
        worker.execute(()->{
            try {
                if(backend==null)backend=new GoBackend(getApplicationContext());
                Config active=null;
                if(connect) {
                    String source=config.toWgQuickString().replaceAll("(?m)^IncludedApplications = .*\\n?","");
                    if(!selected.isEmpty())source=source.replace("[Interface]","[Interface]\nIncludedApplications = "+String.join(", ",selected));
                    active=Config.parse(new BufferedReader(new StringReader(source)));
                }
                backend.setState(tunnel,connect?Tunnel.State.UP:Tunnel.State.DOWN,active);
            } catch(Exception|LinkageError e){ status="تغییر اتصال ناموفق بود، مجوز و کانفیگ را بررسی کنید"; }
            finally {busy=false;}
        });
    }
    protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK){status="عملیات لغو شد";return;}
        if(request==2){change();return;}
        if(request!=1||data==null||data.getData()==null||busy||up)return;
        busy=true;
        worker.execute(()->{
            try(InputStream in=getContentResolver().openInputStream(data.getData())){
                ByteArrayOutputStream buf=new ByteArrayOutputStream();
                byte[] chunk=new byte[4096];
                for(int n;(n=in.read(chunk))!=-1;){
                    if(buf.size()+n>262144)throw new IOException();
                    buf.write(chunk,0,n);
                }
                Config parsed=Config.parse(new ByteArrayInputStream(buf.toByteArray()));
                if(parsed.getPeers().isEmpty())throw new IOException();
                ui.post(()->{
                    config=parsed;
                    selected.clear();
                    selected.addAll(parsed.getInterface().getIncludedApplications());
                    status="آمادهٔ اتصال";
                    busy=false;
                    render();
                });
            }catch(Exception e){ status="فایل معتبر نیست، تنظیمات قبلی حفظ شد"; busy=false; }
        });
    }
    String bytes(long n){return android.text.format.Formatter.formatShortFileSize(this,n);}
    final Runnable tick=new Runnable(){
        public void run(){
            render();
            if(up&&!busy) worker.execute(()->{
                try{
                    Statistics s=backend.getStatistics(tunnel);
                    if(up)traffic="↓  "+bytes(s.totalRx())+"       ↑  "+bytes(s.totalTx());
                }catch(Exception ignored){traffic="—";}
            });
            ui.postDelayed(this,1000);
        }
    };
    protected void onResume(){super.onResume();ui.post(tick);}
    protected void onPause(){ui.removeCallbacks(tick);super.onPause();}
}
