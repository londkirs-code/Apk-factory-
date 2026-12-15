package il.co.londkirs.archive;
import java.util.*;
class SearchTest {
    public static void main(String[] args){
        Map<String,String> names=new HashMap<>();
        Search.remember(names,ReaderCore.key("+972500000000"),"טל");
        Search.remember(names,ReaderCore.key("050-0000000"),"טל");
        assert names.size()==1&&names.containsValue("טל");
        Search.remember(names,"p:0500000000","אביב");
        Search.remember(names,"s:shop","חנות");
        assert names.size()==1&&names.containsValue("");
        assert !Search.boundaries("קודם",0,3)&&Search.boundaries("קוד!",0,3);
        for(int page=0;page<3;page++)for(int filter=0;filter<3;filter++)for(boolean exact:new boolean[]{false,true})
            for(String q:new String[]{"","קוד","קוד חדש","0500000000","+972 50-0000000","0000","Rami","RAMILEVY","טל","[*?]","Bank1","123"}){
                Search s=new Search(page,"p:0500000000",q,filter,exact);
                System.out.println(page+"\t"+filter+"\t"+exact+"\t"+q+"\t"+s.sql+"\t"+String.join("\t",s.args));
            }
    }
}
