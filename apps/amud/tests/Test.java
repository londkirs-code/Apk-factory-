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
  config(29,"start",100L);
  assert plannedAt(29,103)==3;
  for(int rate=1;rate<=MAX_RATE;rate++){
   config(29,"rate",rate);
   Schedule sample=schedule(29,false,100);
   assert sample.finish==100+(562+rate-1)/rate-1;
   int cursor=0;
   for(long d=100;d<=sample.finish;d++){
    Schedule plan=schedule(29,false,d);
    assert plan.from==cursor&&plan.to-plan.from<=rate;
    assert plan.mask(29,plan.pageAt(plan.from))!=0;
    cursor=plan.to;
   }
   assert cursor==562;
  }
  JSONObject first=new JSONObject().put("trackBook",29).put("first",0).put("limit",10).put("start",100).put("rate",1);
  JSONObject second=new JSONObject().put("trackBook",29).put("first",40).put("limit",54).put("start",100).put("rate",3);
  put(state,"tracks",new JSONArray().put(first).put(second));
  assert new Schedule(29,false,101,first).mask(29,0)==2;
  Schedule another=new Schedule(29,false,101,second);
  assert another.from==43&&another.to==46&&another.mask(29,21)==2&&another.mask(29,22)==3;
  assert new Schedule(29,false,104,second).to==54;
  assert new Schedule(29,false,105,second).progress()==0;
  put(second,"anchor",101);put(second,"offset",43);put(second,"rate",12);
  assert new Schedule(29,false,101,second).from==43;
  put(state,"route",new JSONArray().put(0).put(29));put(state,"day",100);put(state,"rate",4);
  Schedule cross=schedule(0,true,162);
  assert cross.mask(0,124)==3&&cross.mask(29,0)==3;
  put(state,"perBook",true);config(0,"rate",4);config(29,"rate",1);
  assert schedule(0,true,163).mask(29,0)==1;
  validate(new JSONObject(state.toString()));
  System.out.println("All daily rates, concurrent plans, boundary and backup tests passed");
 }
 int plannedAt(int b,long now){Schedule p=schedule(b,false,now);return p.pageAt(p.from);}
}
