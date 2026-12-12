(function(seen,previous,waiting,recover){
  if(location.protocol!=="https:" || !/(^|\.)aliexpress\.com$/i.test(location.hostname))return null;
  if(/\/(?:item|i)\//i.test(location.pathname))return {state:"product"};
  const text=el=>(el.innerText||"").replace(/\s+/g," ").trim();
  const visible=el=>el.getClientRects().length && el.ownerDocument.defaultView.getComputedStyle(el).visibility==="visible";
  const prompt=/tap\s*3\s*(?:items|products)\b/i;
  const menu=/earn more coins|explore sponsored items|browse recently viewed items|view super discounts|\bGO\b/i;
  const blocked='button,[disabled],[aria-disabled="true"],[inert],input,select,[role="checkbox"],[class*="cart" i],[class*="buy" i]';
  function scan(doc){
    if(!doc.body || doc.querySelector('input[type=password],iframe[src*=captcha]'))return {state:"protected"};
    let pending;
    for(const frame of doc.querySelectorAll("iframe")){
      if(!visible(frame) || !frame.contentDocument)continue;
      const found=scan(frame.contentDocument);
      if(found.progress!=null || found.state==="transition")return found;
    }
    const view=doc.defaultView;
    for(const meter of doc.querySelectorAll("span,div,p,b,strong,section,header")){
      if(!visible(meter))continue;
      const match=text(meter).match(/^(?:\+\s*5\s*)?([0-3])\s*\/\s*3$/);
      if(!match)continue;
      const progress=+match[1];
      for(let root=meter.parentElement;root;root=root.parentElement){
        const body=text(root);
        if(menu.test(body))break;
        if(!prompt.test(body) && !/browse surprise items/i.test(body))continue;
        if(progress===3)return {state:"complete",progress};
        if(progress<previous || (waiting && progress===previous) || seen.length>=6)
          return {state:"progress",progress};
        const fallback=recover && progress===previous;
        const stats={images:0,small:0,unsafe:0,unknown:0,duplicate:0,covered:0,products:0};
        const result=state=>({state,progress,stats});
        let scroll,lastCard;
        const candidates=[];
        const selector='img,[style*="background"],[role="img"],a[href*="/item/"],a[href*="/i/"],[data-product-id],[data-item-id]';
        for(const photo of root.querySelectorAll(selector+(fallback?',div,span':''))){
          if(!visible(photo) || photo.querySelector('img'))continue;
          const style=view.getComputedStyle(photo);
          const bg=style.backgroundImage||'';
          const src=photo.currentSrc || photo.src || photo.getAttribute('data-src') ||
            (bg.match(/url\(["']?([^"')]+)/)||[])[1];
          if(!src && !photo.matches(selector))continue;
          stats.images++;
          const r=photo.getBoundingClientRect();
          if(r.width<48 || r.height<48 || r.width>view.innerWidth*.8 || r.top+r.height/2<meter.getBoundingClientRect().bottom){
            stats.small++;continue;
          }
          const link=photo.closest("a[href]");
          if(photo.closest(blocked) || (link && !/^https:\/\/([^.\/]+\.)*aliexpress\.com\//i.test(link.href))){
            stats.unsafe++;continue;
          }
          const holder=photo.closest("[data-product-id],[data-item-id]");
          let key=holder && (holder.dataset.productId || holder.dataset.itemId);
          if(!key && link)key=(link.href.match(/(?:\/(?:item|i)\/|[?&](?:itemId|productId)=)(\d+)/i)||[])[1];
          let card=photo.parentElement,meta=false;
          while(card && card!==root && card.getBoundingClientRect().width<view.innerWidth*.85){
            if(/\bsold\b|[₪$€£]\s*\d|extra\s*\d+%/i.test(text(card))){meta=true;break;}
            card=card.parentElement;
          }
          const grid=!!src && r.width>=view.innerWidth*.29 && r.width<=view.innerWidth*.54 &&
            Math.abs(r.height/r.width-1)<.23;
          if(!key && link){stats.unsafe++;continue;}
          if(!key && src && /^(?:https:)?\/\//i.test(src)){
            key="img:"+new URL(src,location.href).pathname.replace(/(\.(?:jpg|png|jpeg|webp))_.*/i,"$1");
          }
          const visual=!!key && key.startsWith('img:') && !meta;
          if(!key || (visual && !(fallback && grid))){stats.unknown++;continue;}
          candidates.push({photo,r,key,grid,visual,card:meta?card:photo});
        }
        for(const {photo,r,key,grid,visual,card} of candidates){
          if(visual && !candidates.some(c=>c.grid && c.key!==key && Math.abs(c.r.left-r.left)>view.innerWidth*.3)){
            stats.unknown++;continue;
          }
          stats.products++;
          lastCard=photo;
          if(seen.includes(key)){stats.duplicate++;continue;}
          const x=r.left+r.width/2,y=r.top+r.height/2;
          const hit=doc.elementFromPoint(x,y);
          if(!hit || !(photo.contains(hit) || (fallback && card.contains(hit) && !hit.closest(blocked+',a[href]') &&
              !/buy|cart|checkout|payment/i.test(text(hit))))){
            stats.covered++;
            if(!scroll)scroll=photo;
            continue;
          }
          if(fallback && doc===document && x>0 && y>0 && x<view.innerWidth && y<view.innerHeight &&
             !hit.closest(blocked) && !/buy|cart|checkout|payment/i.test(text(hit))){
            return {...result("touch"),key,x:x/view.innerWidth,y:y/view.innerHeight};
          }
          photo.click();
          return {...result("opened"),key};
        }
        pending=result("noCard");
        if(scroll){
          scroll.scrollIntoView({block:"center",behavior:"instant"});
          return result("scrolling");
        }
        if(lastCard || (fallback && stats.images)){
          for(let box=lastCard?lastCard.parentElement:root;box;box=box.parentElement){
            if(box.scrollHeight>box.clientHeight+box.scrollTop+2 && (box===doc.scrollingElement || /auto|scroll/.test(view.getComputedStyle(box).overflowY))){
              box.scrollTop+=Math.max(120,box.clientHeight*0.6);
              return result("scrolling");
            }
          }
        }
        if(root===doc.body)break;
      }
    }
    const body=text(doc.body);
    if(previous>=2 && /\bnext round\b/i.test(body) && !menu.test(body))return {state:"transition"};
    return pending || {state:menu.test(body)?"menu":"loading"};
  }
  try{return scan(document);}catch(e){return {state:"error",reason:e.name};}
})($SEEN,$PREVIOUS,$WAITING,$RECOVER)
