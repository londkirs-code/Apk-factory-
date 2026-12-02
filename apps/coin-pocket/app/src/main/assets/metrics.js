(function(){
 if(window.top!==window || !/^\/p\/coin-(?:pc-)?index\//.test(location.pathname) || window.coinMetrics)return;
 const data=window.coinMetrics={};
 const num=x=>{
   const value=typeof x==='number'||typeof x==='string'?String(x).trim():'';
   return /^(?:\d{1,9}|\d{1,3}(?:,\d{3}){1,2})$/.test(value)?Number(value.replace(/,/g,'')):null;
 };
 function read(o){
   if(!o || typeof o!=='object')return;
   const walk=(x,depth)=>{
     if(depth>10 || !x)return;
     if(typeof x==='string' && x.length<100000 && /^[{\[]/.test(x.trim())){
       try{walk(JSON.parse(x),depth+1);}catch(e){} return;
     }
     if(typeof x!=='object')return;
     if(x.name==='userCoinsNum' && num(x.value)!==null)data.balance=num(x.value);
     if(num(x.userCoinsNum)!==null)data.balance=num(x.userCoinsNum);
     if(Array.isArray(x.signQuerySequenceNodeList)){
       const days={};
       for(const seq of x.signQuerySequenceNodeList)for(const node of seq.dailySignNodeList||[]){
         const result=(node.signResultList||[])[0];if(!result)continue;
         const signed=result.signSuccess===true || result.signSuccess==='true';
         days[node.calendarDayDistance]=signed;
         const offset=num(node.calendarDayDistance);
         const prize=(result.prizeInfoList||[]).find(p=>p.prizeType==='coins');
         if(offset!==null && offset<=2 && prize && num(prize.prizeAmount)!==null){
           if(!data.forecast)data.forecast=[];
           data.forecast[offset]=num(prize.prizeAmount);
         }
         if(Number(node.calendarDayDistance)!==0)continue;
         if(signed){data.claimed=true;
           if(prize && num(prize.prizeAmount)!==null)data.reward=num(prize.prizeAmount);
           if(num(result.sequenceNumber)!==null)data.streak=num(result.sequenceNumber);
         }
       }
       let d=days[0]?0:-1,n=0;while(days[d]===true){n++;d--;}
       if(days[d]===false)data.streak=n;
     }
     Object.keys(x).forEach(k=>walk(x[k],depth+1));
   };walk(o.data,0);
 }
 const relevant=url=>{try{const u=new URL(url,location.href);return /(^|\.)aliexpress\.com$/.test(u.hostname)&&/mtop\.aliexpress\.coin\./i.test(u.pathname);}catch(e){return false;}};
 const open=XMLHttpRequest.prototype.open;
 XMLHttpRequest.prototype.open=function(method,url){const res=open.apply(this,arguments);
   if(relevant(url))this.addEventListener('load',()=>{try{read(this.responseType==='json'?this.response:JSON.parse(this.responseText));}catch(e){}},{once:true});return res;};
 if(window.fetch){const fetch=window.fetch;window.fetch=function(input){const p=fetch.apply(this,arguments);
   if(relevant(input.url||input))p.then(r=>r.clone().json()).then(read).catch(()=>{});return p;};}
})();