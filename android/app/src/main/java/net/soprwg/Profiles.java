package net.soprwg;

import android.net.Uri;
import java.io.*;
import java.util.*;
import org.json.*;
import com.wireguard.config.Config;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Profiles {
    static JSONObject obj(Object... fields) throws JSONException {
        JSONObject o=new JSONObject();
        for(int i=0;i<fields.length;i+=2)o.put((String)fields[i],fields[i+1]);
        return o;
    }
    static JSONArray arr(Object o){return new JSONArray().put(o);}
    static String decode(String s) {
        return new String(Base64.getDecoder().decode(s.replaceAll("\\s","").replace('-','+').replace('_','/')),UTF_8);
    }
    static String q(Uri u,String k,String d){String v=u.getQueryParameter(k);return v==null?d:v;}
    static String clean(String s){return s.replaceAll("[\\p{Cntrl}\\p{Cf}]","").trim();}
    static Config wg(String s)throws Exception{return Config.parse(new BufferedReader(new StringReader(s)));}
    static List<JSONObject> parse(String text)throws Exception{
        text=text.replace("\ufeff","").trim();
        ArrayList<JSONObject> list=new ArrayList<>();
        if(text.contains("[Interface]")){
            Config c=wg(text);
            String host=c.getPeers().get(0).getEndpoint().get().getHost();
            list.add(obj("name",host,"host",host,"wg",c.toWgQuickString(),"apps",new JSONArray(c.getInterface().getIncludedApplications()),
                    "except",new JSONArray(c.getInterface().getExcludedApplications())));
        }else if(text.startsWith("{")||text.startsWith("[")){
            JSONArray groups=text.startsWith("[")?new JSONArray(text):arr(new JSONObject(text));
            for(int i=0;i<groups.length();i++){
                JSONObject root=groups.getJSONObject(i);
                JSONArray outs=root.has("outbounds")?root.getJSONArray("outbounds"):arr(root);
                for(int j=0;j<outs.length();j++){
                    JSONObject out=outs.getJSONObject(j);
                    if(!Arrays.asList("vless","vmess","shadowsocks","trojan","socks","http").contains(out.optString("protocol")))continue;
                    JSONObject cfg=out.getJSONObject("settings");
                    JSONObject server=cfg.has("vnext")?cfg.getJSONArray("vnext").getJSONObject(0):
                        cfg.has("servers")?cfg.getJSONArray("servers").getJSONObject(0):cfg;
                    JSONObject stream=out.optJSONObject("streamSettings");
                    if(stream!=null)check(stream);
                    check(cfg);
                    list.add(profile(root.optString("remarks",out.optString("tag")),server.getString("address"),
                        obj("protocol",out.getString("protocol"),"settings",cfg,"streamSettings",stream)));
                }
            }
        }else{
            if(!text.contains("://"))text=decode(text);
            for(String line:text.split("\\r?\\n")){
                line=line.trim();
                if(line.matches("^(vless|vmess|trojan|ss)://.*")) {
                    try{list.add(link(line));}catch(Exception ignored){}
                }
                if(list.size()>200)throw new IOException();
            }
        }
        if(list.isEmpty()||list.size()>200)throw new IOException();
        return list;
    }
    static void check(Object v)throws Exception {check(v,0);}
    static void check(Object v,int depth)throws Exception{
        if(depth>14)throw new IOException();
        if(v instanceof JSONObject){
            JSONObject o=(JSONObject)v;
            for(Iterator<String> it=o.keys();it.hasNext();){
                String k=it.next();
                if(k.matches("(?i).*(file|sockopt|dialerProxy|certificate|browser|proxySettings|downloadSettings|finalmask|allowInsecure).*"))throw new IOException();
                check(o.get(k),depth+1);
            }
        }else if(v instanceof JSONArray){
            JSONArray a=(JSONArray)v;
            for(int i=0;i<a.length();i++)check(a.get(i),depth+1);
        }
    }
    static JSONObject profile(String name,String host,JSONObject out)throws Exception{
        if(host==null||host.isEmpty()||host.startsWith("-")||host.matches(".*[\\s/].*"))throw new IOException();
        out.put("tag","proxy");
        return obj("name",clean(name==null||name.isEmpty()?host:name),"host",host,"out",out,"apps",new JSONArray());
    }
    static JSONObject link(String line)throws Exception{
        Uri u=Uri.parse(line);
        String proto=u.getScheme(),host=u.getHost(),id=u.getUserInfo(),name=u.getFragment();
        int port=u.getPort();
        String net=q(u,"type","tcp"),sec=q(u,"security",proto.equals("trojan")?"tls":"none");
        String path=q(u,"path","/"),web=q(u,"host",""),sni=q(u,"sni",host);
        String cipher="auto";
        if(proto.equals("vmess")){
            JSONObject v=new JSONObject(decode(line.substring(8).split("#")[0]));
            host=v.getString("add");port=v.getInt("port");id=v.getString("id");name=v.optString("ps");
            net=v.optString("net","tcp");web=v.optString("host");path=v.optString("path","/");
            sni=v.optString("sni",host);sec=v.optString("tls","none");cipher=v.optString("scy","auto");
        }
        if(proto.equals("ss")&&id==null){
            u=Uri.parse("ss://"+decode(line.substring(5).split("#")[0]));
            host=u.getHost();port=u.getPort();id=u.getUserInfo();
        }
        if(port<1||port>65535||id==null||id.isEmpty())throw new IOException();
        JSONObject server=obj("address",host,"port",port),settings;
        if(proto.equals("ss")){
            if(u.getQueryParameter("plugin")!=null)throw new IOException();
            proto="shadowsocks";
            String[] parts=(id.contains(":")?id:decode(id)).split(":",2);
            settings=obj("servers",arr(server.put("method",parts[0]).put("password",parts[1])));
        }else if(proto.equals("trojan"))settings=obj("servers",arr(server.put("password",id)));
        else {
            JSONObject user=obj("id",id);
            if(proto.equals("vless"))user.put("encryption",q(u,"encryption","none")).put("flow",q(u,"flow",""));
            else user.put("security",cipher);
            settings=obj("vnext",arr(server.put("users",arr(user))));
        }
        if(sec.isEmpty())sec="none";
        JSONObject stream=obj("network",net,"security",sec);
        if("tls".equals(sec))stream.put("tlsSettings",obj("serverName",sni,"fingerprint",q(u,"fp","chrome")));
        else if("reality".equals(sec))stream.put("realitySettings",obj("serverName",sni,"fingerprint",q(u,"fp","chrome"),
                "publicKey",q(u,"pbk",""),"shortId",q(u,"sid",""),"spiderX",q(u,"spx","")));
        else if(!"none".equals(sec))throw new IOException();
        switch(net){
            case "ws": case "httpupgrade": case "xhttp":
                stream.put(net+"Settings",obj("path",path,"host",web));break;
            case "grpc":stream.put("grpcSettings",obj("serviceName",q(u,"serviceName",path)));break;
            case "tcp":case "raw":break;
            default:throw new IOException();
        }
        return profile(name,host,obj("protocol",proto,"settings",settings,"streamSettings",stream));
    }
    static String config(JSONObject p)throws Exception{
        return obj("log",obj("loglevel","none"),"stats",obj(),"policy",obj("system",obj("statsOutboundUplink",true,"statsOutboundDownlink",true)),
            "inbounds",arr(obj("protocol","tun","tag","tun-in","settings",obj("name","soprwg","mtu",1400))),
            "outbounds",arr(p.getJSONObject("out"))).toString();
    }
}
