(function(seen,previous,waiting,recover,plan,prior){
  if(location.protocol!=="https:" || !/(^|\.)aliexpress\.com$/i.test(location.hostname))return null;
  if(/\/(?:item|i)\//i.test(location.pathname))return {state:"product"};
  const text=el=>(el.innerText||"").replace(/\s+/g," ").trim();
  const visible=el=>el.getClientRects().length && el.ownerDocument.defaultView.getComputedStyle(el).visibility==="visible";
  const prompt=/tap\s*3\s*(?:items|products)\b/i;
  const menu=/earn more coins|explore sponsored items|browse recently viewed items|view super discounts|\bGO\b/i;
  const blocked='button,[disabled],[aria-disabled="true"],[inert],input,select,[role="checkbox"],[class*="cart" i],[class*="buy" i]';
  function scan(doc){
    if(!doc.body)return {state:"loading"};
    if(doc.querySelector('input[type=password],iframe[src*=captcha]'))return {state:"protected"};
    let pending;
    const memory=doc.__coinScroll || (doc.__coinScroll={last:null,stalls:0});
    for(const frame of doc.querySelectorAll("iframe")){
      if(!visible(frame) || !frame.contentDocument)continue;
      const found=scan(frame.contentDocument);
      if(found.progress!=null || found.state==="transition")return found;
    }
    const view=doc.defaultView;
    for(const meter of doc.querySelectorAll("span,div,p,b,strong,section,header")){
      if(!visible(meter))continue;
      const match=text(meter).match(/^(?:\+\s*\d{1,3}\s*)?([0-3])\s*\/\s*3$/);
      if(!match)continue;
      const progress=+match[1];
      for(let root=meter.parentElement;root;root=root.parentElement){
        const body=text(root);
        if(menu.test(body))break;
        if(!prompt.test(body) && !/browse surprise items/i.test(body))continue;
        if(progress===3)return {state:"complete",progress};
        if(progress<previous || waiting || seen.length>=6)
          return {state:"progress",progress};
        const fallback=recover && progress===previous;
        const stats={images:0,small:0,unsafe:0,unknown:0,duplicate:0,covered:0,offscreen:0,overlay:0,empty:0,products:0,visible:0};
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
        // Inspect all ancestors before moving the list. A header alone can have ten decorative images.
        if(!candidates.length){
          if(!pending || pending.stats.images<stats.images)pending=result("noCard");
          continue;
        }
        const signature=candidates.map(c=>c.key+"@"+Math.round(c.r.top)).join("|");
        if(memory.last!=null){
          memory.stalls=signature===memory.last?memory.stalls+1:0;
          stats.changed=signature!==memory.last;
          memory.last=null;
        }
        stats.stalls=memory.stalls;
        // Keep prior visits as a last resort if the site offers only a small grid.
        candidates.sort((a,b)=>Number(prior.includes(a.key))-Number(prior.includes(b.key)));
        for(const {photo,r,key,grid,visual,card} of candidates){
          if(visual && !candidates.some(c=>c.grid && c.key!==key && Math.abs(c.r.left-r.left)>view.innerWidth*.3)){
            stats.unknown++;continue;
          }
          stats.products++;
          lastCard=photo;
          if(seen.includes(key)){stats.duplicate++;continue;}
          let point=null, inBounds=false, occupied=false;
          for(const [fx,fy] of [[.5,.5],[.25,.35],[.75,.35],[.5,.75],[.5,.15]]){
            const x=r.left+r.width*fx,y=r.top+r.height*fy;
            if(x<=0 || y<=0 || x>=view.innerWidth || y>=view.innerHeight)continue;
            inBounds=true;
            const hit=doc.elementFromPoint(x,y);
            if(!hit)continue;
            occupied=true;
            if(hit.closest(blocked) || /buy now|add to cart|checkout|payment/i.test(text(hit)))continue;
            const link=hit.closest('a[href]');
            if(link && link!==photo.closest('a[href]'))continue;
            const direct=photo.contains(hit);
            const wrapper=direct || card.contains(hit) || (hit.contains(photo) && hit.getBoundingClientRect().width<=r.width*1.2);
            if(direct || wrapper){point={x,y,direct};break;}
          }
          if(!point){
            stats.covered++;
            if(!inBounds)stats.offscreen++;else if(!occupied)stats.empty++;else stats.overlay++;
            if(!scroll || !inBounds && scroll.getBoundingClientRect().top<0)scroll=photo;
            continue;
          }
          stats.visible++;
          memory.stalls=0;
          if(plan!=null && plan!==key)return {...result("plan"),key};
          if((fallback || !point.direct) && doc===document){
            return {...result("touch"),key,x:point.x/view.innerWidth,y:point.y/view.innerHeight};
          }
          photo.click();
          return {...result("opened"),key};
        }
        pending=result("noCard");
        if(memory.stalls>=3)return result("stuck");
        let box=(scroll||lastCard)?.parentElement;
        while(box && !(box.scrollHeight>box.clientHeight+2 && (box===doc.scrollingElement || /auto|scroll/.test(view.getComputedStyle(box).overflowY))))box=box.parentElement;
        if(!scroll && !box)continue;
        const before=box?box.scrollTop:0;
        if(scroll && memory.stalls===0)scroll.scrollIntoView({block:"center",behavior:"instant"});
        else if(box){
          const dy=Math.max(100,box.clientHeight*.55);
          box.scrollTop=memory.stalls>=2 || before+box.clientHeight>=box.scrollHeight-2?0:before+dy;
        }else scroll.scrollIntoView({block:memory.stalls===1?"end":"start",behavior:"instant"});
        memory.last=signature;
        stats.before=Math.round(before);
        stats.after=box?Math.round(box.scrollTop):-1;
        stats.height=box?box.scrollHeight:0;
        stats.viewport=box?box.clientHeight:view.innerHeight;
        return result("scrolling");

      }
    }
    const body=text(doc.body);
    if(previous>=2 && /\bnext round\b/i.test(body) && !menu.test(body))return {state:"transition"};
    return pending || {state:menu.test(body)?"menu":"loading"};
  }
  try{
    const answer=scan(document);
    answer.chars=(document.body?.innerText||"").length;
    answer.frames=document.querySelectorAll("iframe").length;
    return answer;
  }catch(e){return {state:"error",reason:e.name};}
})($SEEN,$PREVIOUS,$WAITING,$RECOVER,$PLAN,$PRIOR)
