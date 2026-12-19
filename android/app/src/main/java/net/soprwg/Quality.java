package net.soprwg;

import java.util.*;
import java.io.*;
import java.util.regex.*;
import java.util.concurrent.TimeUnit;
import java.text.SimpleDateFormat;
import org.json.*;
import libv2ray.Libv2ray;

final class Quality {
    static double ping(String host)throws Exception{
        if(!host.matches("[a-zA-Z0-9:.%_-]+")||host.startsWith("-"))return -1;
        Process p=new ProcessBuilder("/system/bin/ping","-n","-c","1","-W","2",host).start();
        try{
            if(!p.waitFor(4,TimeUnit.SECONDS))return -1;
            try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()))){
                Pattern pattern=Pattern.compile("time[=<]([0-9.]+)");
                for(String line;(line=r.readLine())!=null;){
                    Matcher m=pattern.matcher(line);
                    if(m.find())return Double.parseDouble(m.group(1));
                }
            }
            return -1;
        }finally{p.destroy();}
    }
    static double test(JSONObject p)throws Exception{
        double[] times=new double[3];
        for(int i=0;i<times.length;i++){
            try{times[i]=p.has("wg")?ping(p.getString("host")):
                Libv2ray.measureOutboundDelay(Profiles.config(p),"https://www.gstatic.com/generate_204");}
            catch(Exception e){times[i]=-1;}
        }
        return record(p,times);
    }
    static double record(JSONObject p,double[] times)throws Exception{
        int n=0;
        double total=0,jitter=0,prev=0;
        for(double ms:times)if(ms>=0){
            total+=ms;if(n++>0)jitter+=Math.abs(ms-prev);prev=ms;
        }
        double avg=n==0?1000:total/n;
        jitter/=Math.max(1,n-1);
        double loss=100.0*(times.length-n)/times.length;
        JSONArray h=p.optJSONArray("history");
        if(h==null)p.put("history",h=new JSONArray());
        h.put(Profiles.obj("time",new SimpleDateFormat("MM/dd HH:mm",Locale.US).format(new Date()),
            "avg",n==0?-1:Math.round(avg),"jitter",Math.round(jitter),"fail",Math.round(loss),"score",avg+jitter+10*loss));
        if(h.length()>8)h.remove(0);
        double score=0;
        for(int i=Math.max(0,h.length()-5);i<h.length();i++)score+=h.getJSONObject(i).getDouble("score");
        return n==0?Double.POSITIVE_INFINITY:score/Math.min(5,h.length());
    }
    static String history(JSONObject p){
        JSONArray h=p.optJSONArray("history");
        StringBuilder text=new StringBuilder();
        if(h!=null)for(int i=h.length()-1;i>=0;i--){
            JSONObject a=h.optJSONObject(i);
            text.append(a.optString("time")).append("   ").append(a.optInt("avg")<0?"—":a.optInt("avg")+" ms")
                .append("   Δ ").append(a.optInt("jitter")).append("   × ").append(a.optInt("fail")).append("%\n");
        }
        return text.toString();
    }
}
