package il.co.londkirs.amud;
import java.io.*;import org.json.*;
class Test extends Study{
 Test()throws Exception{super(read(new FileInputStream("assets/index.json")),new JSONObject());}
 public static void main(String[] a)throws Exception{new Test().run();}
 void run()throws Exception{
  int pages=0,n=0,z=0;for(int b=0;b<N;b++){JSONArray t=new JSONArray(read(new FileInputStream("assets/"+b+".json")));assert size(b)==t.length();
  for(int i=0;i<size(b);i++){assert count(b,i)==t.getJSONArray(i).length();assert find(b,ref(b,i))==i;label(ref(b,i));if(b<N){pages++;n+=count(b,i);if(count(b,i)==0)z++;}}}
  System.out.println(pages+" "+n+" "+z+" "+jewish(day(2024,9,3))+" "+jewish(day(2026,11,17)));assert pages==5349&&n==25255&&z==198;
  assert goal(29,0)==3;JSONObject r=new JSONObject("{\"g\":true,\"r\":true,\"t\":\"111000\"}");config(29,"2a",r);assert total(29)==1&&total(0)==0;
  config(29,"pct",100);assert total(29)==0;assert count(29,find(29,"71b"))==7;validate(new JSONObject(state.toString()));
 }
}
