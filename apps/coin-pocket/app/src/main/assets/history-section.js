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
  if (window.coinHistoryOpened || !/^\/p\/coin-(?:pc-)?index(?:\/|$)/.test(location.pathname))
    return /Coins savings recap/i.test(document.body.innerText)?'recap':inaccessibleFrame?'frame':'waiting_recap';
  const nodes=Array.from(document.querySelectorAll('div,span,a,button,svg,img,i'));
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
  if(!balance && !worth){
    const compact=/^[\d,\s]+[≈~≃]\s*[₪$€£¥₹₽₺₩]\s*\d+(?:[.,]\d+)*\s*[>›❯»]?$/;
    const pill=nodes.find(el=>visible(el) && compact.test(text(el)));
    if(pill){
      const action=pill.closest('button,a,[role="button"]') ||
        [pill,pill.parentElement,pill.parentElement?.parentElement].find(el=>el && compact.test(text(el)) &&
          (getComputedStyle(el).cursor==='pointer' || el.querySelector('svg,[class*="arrow" i],[class*="chevron" i]')));
      if(action || pill.parentElement && compact.test(text(pill.parentElement))){
        (action || pill.parentElement).click();window.coinHistoryOpened=true;return 'clicked';
      }
    }
  }
  if(!arrow && balance){
    const sibling=balance.nextElementSibling;
    if(sibling && visible(sibling) && (/^[>›❯]$/.test(text(sibling)) || /arrow|chevron/i.test(sibling.getAttribute('class')||'')))arrow=sibling;
  }
  const target=arrow || (balance && (balance.closest('a,button,[role="button"]') ||
    (/[>›❯]$/.test(text(balance))?balance:null)));
  if(!target)return balance || worth?'missing_arrow':'missing_balance';
  target.click(); window.coinHistoryOpened=true;return 'clicked';
})
