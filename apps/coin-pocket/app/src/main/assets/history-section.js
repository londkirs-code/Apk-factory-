// Called in the signed-in history WebView; the site's filter owns the transaction list.
(function selectSection(index) {
  const names = [
    ['All','הכל','הכול'], ['Earned','התקבלו','נצברו'], ['Used','נוצלו','בשימוש'], ['Expired','פג תוקף','פגו תוקף']
  ];
  const docs = [document];
  let inaccessibleFrame=false;
  for (const frame of document.querySelectorAll('iframe')) {
    try { if (frame.contentDocument) docs.push(frame.contentDocument); else inaccessibleFrame=true; } catch (_) {inaccessibleFrame=true;}
  }
  const visible = el => el.getClientRects().length && el.ownerDocument.defaultView.getComputedStyle(el).visibility !== 'hidden';
  const text = el => (el.innerText || el.textContent || '').trim();
  for (const doc of docs) {
    if (!doc.body) continue;
    const nodes = Array.from(doc.querySelectorAll('[role="tab"],button,a,span,div')).filter(el =>
      el.childElementCount < 2 && visible(el) && text(el).length < 16);
    const tabs = names.map(labels => nodes.find(el => labels.includes(text(el))));
    if (tabs.every(Boolean)) {
      const tab = tabs[index];
      tab.scrollIntoView({block:'start'});
      tab.click();
      return 'selected';
    }
  }
  if (!document.body) return 'loading';
  if (/^(?:AliExpress\s*)?(?:log in|sign in)$/i.test(document.body.innerText.trim()) ||
      location.hostname === 'login.aliexpress.com') return 'login';
  if(window.coinHistoryOpened){
    for(const frame of document.querySelectorAll('iframe[src]')){
      if(!visible(frame) || frame.contentDocument)continue;
      const url=new URL(frame.src,location.href);
      const hint=[url.pathname,frame.title,frame.id].join(' ');
      if(url.protocol==='https:' && /(^|\.)aliexpress\.com$/i.test(url.hostname) &&
          /coin/i.test(hint) && /history|recap|transaction|ledger|detail|record/i.test(hint))
        return 'history-frame:'+url.href;
    }
  }
  const waitState=()=>/Coins savings recap/i.test(document.body.innerText)?'recap':inaccessibleFrame?'frame':'waiting_recap';
  const now=Date.now(), attempts=window.coinHistoryAttempts||0;
  if(!/^\/p\/coin-(?:pc-)?index(?:\/|$)/.test(location.pathname) ||
     (attempts && (attempts>=3 || now-window.coinHistoryLast<12000)))return waitState();
  const clicked=()=>{
    window.coinHistoryOpened=true;
    window.coinHistoryAttempts=attempts+1;
    window.coinHistoryLast=now;
  };
  const nodes=Array.from(document.querySelectorAll('div,span,a,button,svg,img,i'));
  // Match the whole header including hidden currency slides and animated digit columns.
  // A separate "Worth" under tomorrow's reward must not suppress this layout.
  const compact=el=>text(el).replace(/[\u200b-\u200f\u061c\ufeff\s]/g,'');
  const pair=/^(?:[\d,]+(?:\+\d+)?|\+\d+)?(?:[≈~≃](?:US)?[₪$€£¥₹₽₺₩]\d+(?:[.,]\d+)*){1,5}[>›❯»]?$/i;
  const width=document.defaultView.innerWidth||360;
  const height=document.defaultView.innerHeight||640;
  const pills=[];
  for(const el of nodes){
    if(!el.getBoundingClientRect || !visible(el))continue;
    const r=el.getBoundingClientRect();
    if(r.top<0 || r.bottom>height*.45 || r.width<width*.18 || r.width>width*.8 ||
       r.height<12 || r.height>height*.2 || r.width<r.height*1.6 || !pair.test(compact(el)))continue;
    if(el.closest('input,form,[role="search"],[disabled],[aria-disabled="true"]') ||
       el.querySelector('input,[role="search"],textarea'))continue;
    const style=document.defaultView.getComputedStyle(el);
    if(style.pointerEvents==='none' || style.opacity==='0')continue;
    const explicit=el.closest('button,a,[role="button"]')===el || typeof el.onclick==='function' || style.cursor==='pointer';
    const arrow=el.querySelector('[class*="arrow" i],[class*="chevron" i],svg');
    const amount=/^\d/.test(compact(el));
    if(!amount && !explicit && !arrow)continue;
    pills.push({el,r,score:(amount?8:0)+(explicit?4:0)+(arrow?2:0)+r.width/width});
  }
  pills.sort((a,b)=>b.score-a.score);
  for(const {el,r} of pills){
    const x=r.left+r.width/2,y=r.top+r.height/2;
    const hit=document.elementFromPoint?document.elementFromPoint(x,y):el;
    if(!hit || (hit!==el && !el.contains(hit)))continue;
    if(attempts===1 && document.elementFromPoint){
      clicked();
      return 'tap:'+x/width+':'+y/height;
    }
    if(attempts===2){
      const end=document.elementFromPoint && document.elementFromPoint(r.right-r.height*.33,y);
      if(end && el.contains(end) && typeof end.click==='function'){
        clicked();end.click();return 'pill-arrow';
      }
    }
    clicked();el.click();return 'pill';
  }
  if(pills.length)return 'covered';
  const worth=nodes.find(el=>el.childElementCount<2 && visible(el) && /^(?:worth|שווי)\s*[₪$€£\d]/i.test(text(el)));
  let balance=Array.from(document.querySelectorAll('.mycoin-content-right-money,[data-testid="coin-balance"],[class*="aecoin-coinBalance-"]')).find(visible);
  let arrow;
  if(worth){
    const w=worth.getBoundingClientRect();
    // The marked chevron is in the short balance row directly ABOVE the worth,
    // to the right of its digits. Back, menu and "Earn more" sit outside it.
    const near=nodes.filter(el=>{
      if(!visible(el))return false;
      const r=el.getBoundingClientRect();
      return r.bottom<=w.top+4 && w.top-r.bottom<Math.max(30,w.height*2) &&
        r.left>=w.left-10 && r.left<w.right+Math.max(50,w.width*.5);
    });
    const numbers=near.filter(el=>/^[\d,]+$/.test(text(el)));
    arrow=near.find(el=>{
      const icon=/^[>›❯»]$/.test(text(el)) || (!text(el) && (/arrow|chevron/i.test(el.getAttribute('class') || '') || /^(svg|img)$/i.test(el.tagName)));
      if(!icon)return false;
      const r=el.getBoundingClientRect();
      return numbers.some(n=>{
        const b=n.getBoundingClientRect();
        return r.left>=b.right-3 && r.left-b.right<Math.max(42,b.height) && r.top<b.bottom && r.bottom>b.top;
      });
    });
    if(!balance)balance=near.find(el=>/^[\d,\s]+[>›❯]$/.test(text(el)));
  }
  if(attempts && !balance && !arrow)return waitState();
  if(!arrow && balance){
    const sibling=balance.nextElementSibling;
    if(sibling && visible(sibling) && (/^[>›❯]$/.test(text(sibling)) || /arrow|chevron/i.test(sibling.getAttribute('class')||'')))arrow=sibling;
  }
  const target=arrow || (balance && (balance.closest('a,button,[role="button"]') ||
    (/[>›❯]$/.test(text(balance))?balance:null)));
  if(!target)return balance || worth?'missing_arrow':'missing_balance';
  clicked();target.click();return 'clicked';
})
