// Collect visible transactions while the official list loads older months.
(function readRows(section) {
  const docs=[document];
  for(const f of document.querySelectorAll('iframe'))try{if(f.contentDocument)docs.push(f.contentDocument);}catch(_){}
  const date=/\b(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\.?\s+\d{1,2},?\s+\d{4}\s+\d{1,2}:\d{2}\b|\b\d{1,2}[./-]\d{1,2}[./-]\d{4}\s+\d{1,2}:\d{2}\b/i;
  const amount=/^[+\-−]?\s*\d[\d,]*$/;
  const wanted=[['All','הכול','הכל'],['Earned','התקבלו','נצברו'],['Used','נוצלו','בשימוש'],['Expired','פג תוקף','פגו תוקף']][section];
  for(const doc of docs){
    if(!doc.body)continue;
    const visible=el=>el.getClientRects().length && doc.defaultView.getComputedStyle(el).visibility!=='hidden';
    const nodes=Array.from(doc.querySelectorAll('span,div,time,p,button,[role="tab"]'));
    const tab=nodes.find(el=>el.childElementCount<2 && visible(el) && wanted.includes((el.innerText||'').trim()));
    if(!tab)continue;
    const selectedTab=tab.closest('[aria-selected]');
    if(selectedTab && selectedTab.getAttribute('aria-selected')==='false')continue;
    const lines=el=>(el.innerText||'').split(/\n/).map(x=>x.trim()).filter(Boolean);
    const rows=[];
    let last=tab;
    for(const el of nodes){
      if(el.childElementCount || !visible(el) || !date.test(el.innerText||''))continue;
      for(let box=el.parentElement;box && box!==doc.body;box=box.parentElement){
        const parts=lines(box);
        if(parts.filter(x=>date.test(x)).length>1)break;
        const pos=parts.findIndex(x=>amount.test(x));
        if(pos<0)continue;
        const title=parts.find(x=>!amount.test(x) && !date.test(x) && !/order\s*id|מספר הזמנה|^[:\s\d]+$/i.test(x));
        if(!title)continue;
        const order=parts.join(' ').match(/(?:order\s*id|מספר הזמנה)\s*[:：\s]*(\d+)/i);
        rows.push({title,date:el.innerText.match(date)[0],amount:parts[pos],order:order?order[1]:''});
        last=box;break;
      }
    }
    // A tab can change its highlight before replacing the previous transaction list.
    if(rows.some(r=>(section===1 && !r.amount.startsWith('+')) ||
                    (section===2 && !/^[-−]/.test(r.amount)) ||
                    (section===3 && !/expired|פג/i.test(r.title))))return null;
    let scroller=last.parentElement;
    while(scroller && !(scroller.scrollHeight>scroller.clientHeight+4 && /auto|scroll/.test(doc.defaultView.getComputedStyle(scroller).overflowY)))scroller=scroller.parentElement;
    scroller=scroller || doc.scrollingElement;
    const bottom=!!scroller && scroller.scrollTop+scroller.clientHeight>=scroller.scrollHeight-4;
    const scrollHeight=scroller?scroller.scrollHeight:0;
    let retried=false;
    if(scroller){
      if(bottom && scrollHeight>scroller.clientHeight+4){
        // Move away from the edge and back to retrigger lazy loading.
        scroller.scrollTop-=Math.max(48,Math.round(scroller.clientHeight*0.2));
        doc.defaultView.requestAnimationFrame(()=>{scroller.scrollTop=scroller.scrollHeight;});
        retried=true;
      }else{
        scroller.scrollTop+=Math.max(120,Math.round(scroller.clientHeight*0.72));
      }
    }
    const body=doc.body.innerText||'';
    return {rows, empty:/no (?:records|transactions|coin records)|אין (?:רשומות|תנועות)/i.test(body),
      bottom,scrollHeight,retried};
  }
  return null;
})
