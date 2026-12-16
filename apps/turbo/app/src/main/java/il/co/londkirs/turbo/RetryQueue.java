package il.co.londkirs.turbo;

import java.util.*;

/** One initial pass and one deferred retry. A retry never increases the denominator. */
final class RetryQueue {
 private final ArrayDeque<String> pending;
 private final Set<String> retried=new HashSet<>(),resolved=new HashSet<>();
 final List<String> failed=new ArrayList<>();
 final int total;
 RetryQueue(Collection<String> ids){
  pending=new ArrayDeque<>(new LinkedHashSet<>(ids));total=pending.size();
 }
 String take(){return pending.pollFirst();}
 boolean retry(String id){return retried.contains(id);}
 int completed(){return resolved.size();}
 void complete(String id){resolved.add(id);}
 boolean defer(String id){
  if(resolved.contains(id))return false;
  if(retried.add(id)){pending.addLast(id);return true;}
  resolved.add(id);failed.add(id);return false;
 }
 void stop(){pending.clear();}
}
