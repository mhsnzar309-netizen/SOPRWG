package net.soprwg;

import android.content.Context;
import android.net.*;
import android.os.SystemClock;
import java.io.IOException;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import libv2ray.CoreController;

final class Verify {
    static final String TARGET="https://www.gstatic.com/generate_204";
    static long test(Context context,boolean xray)throws Exception {
        if(xray){
            CoreController core=XService.core;
            if(core==null||!core.getIsRunning())throw new IOException();
            return core.measureDelay(TARGET);
        }
        ConnectivityManager manager=context.getSystemService(ConnectivityManager.class);
        Network vpn=manager.getActiveNetwork();
        NetworkCapabilities caps=manager.getNetworkCapabilities(vpn);
        LinkProperties lp=manager.getLinkProperties(vpn);
        if(caps==null||!caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)||lp==null||
                lp.getRoutes().stream().noneMatch(r->r.isDefaultRoute()))throw new NoRoute();
        long start=SystemClock.elapsedRealtime();
        HttpsURLConnection connection=(HttpsURLConnection)vpn.openConnection(java.net.URI.create(TARGET).toURL());
        connection.setUseCaches(false);
        connection.setConnectTimeout(6000);connection.setReadTimeout(6000);
        connection.setInstanceFollowRedirects(false);
        try{
            if(connection.getResponseCode()!=204||!vpn.equals(manager.getActiveNetwork()))throw new IOException();
            return SystemClock.elapsedRealtime()-start;
        }finally{connection.disconnect();}
    }
    static final class NoRoute extends IOException {private static final long serialVersionUID=1L;}
}
