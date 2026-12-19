package net.soprwg;

import android.app.*;
import android.content.*;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import libv2ray.*;
import java.util.*;

public final class XService extends VpnService {
    static volatile CoreController core;
    static volatile XService current;
    ParcelFileDescriptor fd;
    long rx,tx;
    volatile boolean cancelled;
    static synchronized void init(Context c){
        go.Seq.setContext(c.getApplicationContext());
        Libv2ray.initCoreEnv(c.getFilesDir().getAbsolutePath(),"");
    }
    public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null||"stop".equals(intent.getAction())){end();return START_NOT_STICKY;}
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("vpn","SOPRWG",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,XService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        startForeground(21,new Notification.Builder(this,"vpn").setSmallIcon(R.drawable.logo)
            .setContentTitle("SOPRWG • Xray").setContentIntent(open).setOngoing(true)
            .addAction(new Notification.Action.Builder(null,"قطع اتصال",stop).build()).build());
        current=this;
        Main.worker.execute(()->{
            try{
                init(this);
                Builder b=new Builder().setSession("SOPRWG").setMtu(1400)
                    .addAddress("172.29.0.1",30).addAddress("fd42:736f::1",126)
                    .addRoute("0.0.0.0",0).addRoute("::",0).addDnsServer("1.1.1.1");
                if(Main.selected.isEmpty()||Main.exclude){
                    b.addDisallowedApplication(getPackageName());
                    for(String id:Main.selected)b.addDisallowedApplication(id);
                }else for(String id:Main.selected)b.addAllowedApplication(id);
                if(cancelled)throw new IllegalStateException();
                fd=Objects.requireNonNull(b.establish());
                core=Libv2ray.newCoreController(new CoreCallbackHandler(){
                    public long startup(){return 0;}
                    public long shutdown(){return 0;}
                    public long onEmitStatus(long code,String text){return 0;}
                });
                core.startLoop(Profiles.config(Main.active()),fd.getFd());
                if(!core.getIsRunning()||cancelled)throw new IllegalStateException();
                Main.connected(true);
                Main.busy=false;
            }catch(Exception|LinkageError e){close(true);}
        });
        return START_NOT_STICKY;
    }
    void counters(){
        if(core==null)return;
        for(String row:core.queryAllOutboundTrafficStats().split(";")){
            String[] a=row.split(",");
            if(a.length!=3)continue;
            if(a[1].equals("downlink"))rx+=Long.parseLong(a[2]);
            else tx+=Long.parseLong(a[2]);
        }
        Main.rx=rx;Main.tx=tx;
    }
    synchronized void end(){
        if(cancelled)return;
        cancelled=true;
        Main.busy=true;
        Main.worker.execute(()->close(false));
    }
    void close(boolean failed){
        if(current!=this)return;
        cancelled=true;
        try{if(core!=null)core.stopLoop();}catch(Exception ignored){}
        core=null;
        try{if(fd!=null)fd.close();}catch(Exception ignored){}
        current=null;
        Main.connected(false);
        if(failed)Main.status="راه‌اندازی Xray ناموفق بود";
        if(failed)Main.failed();else Main.busy=false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }
    public void onRevoke(){end();}
    public void onDestroy(){if(current==this)end();super.onDestroy();}
}
