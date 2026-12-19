package net.soprwg;
import java.util.*;
import org.json.*;
import java.nio.file.*;
public class Smoke {
    public static void main(String[] args)throws Exception{
        JSONObject p=new JSONObject();
        assert Quality.record(p,new double[]{10,20,30})==30;
        assert Double.isInfinite(Quality.record(p,new double[]{-1,-1,-1}));
        for(int i=0;i<10;i++)Quality.record(p,new double[]{30,30,30});
        assert p.getJSONArray("history").length()==8;
        assert Quality.record(p,new double[]{40,40,40})==32;
        String config="[Interface]\nAddress=10.1.0.2/32\nPrivateKey="+Base64.getEncoder().encodeToString(new byte[32])+
            "\n[Peer]\nPublicKey="+Base64.getEncoder().encodeToString(new byte[32])+"\nEndpoint=example.com:51820\nAllowedIPs=0.0.0.0/0";
        assert Profiles.parse(config).get(0).getString("host").equals("example.com");
        String id="3ed011b6-9e4a-42dc-b833-d44116114931";
        String lines="vless://"+id+"@example.com:443?security=tls&type=ws&path=%2Fa#One\n"+
            "trojan://pass@example.com:443?security=tls#Two\n"+
            "ss://YWVzLTI1Ni1nY206cGFzcw@example.com:443#Three\n"+
            "vmess://"+Base64.getEncoder().encodeToString(Profiles.obj("add","example.com","port",443,"id",id,"net","tcp").toString().getBytes());
        List<JSONObject> items=Profiles.parse(Base64.getEncoder().encodeToString(lines.getBytes()));
        assert items.size()==4:items;
        int i=0;
        for(JSONObject item:items){
            String json=Profiles.config(item);
            assert Profiles.parse(json).size()==1;
            Files.writeString(Path.of("fixture"+(++i)+".json"),json);
        }
        try{Profiles.parse("bad input");throw new AssertionError();}catch(Exception ok){}
        System.out.println("PASS: score, loss, last five, bounded history, WireGuard, subscription, 4 link types, JSON and invalid input");
    }
}
