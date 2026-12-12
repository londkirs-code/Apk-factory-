(function(seen,previous,waiting){
  if(location.protocol!=="https:" || !/(^|\.)aliexpress\.com$/i.test(location.hostname))return null;
  if(/\/(?:item|i)\//i.test(location.pathname))return {state:"product"};
  const text=el=>(el.innerText||"").replace(/\s+/g," ").trim();
  const visible=el=>el.getClientRects().length && el.ownerDocument.defaultView.getComputedStyle(el).visibility==="visible";
  const prompt=/tap\s*3\s*(?:items|products)\b/i;
  const menu=/earn more coins|explore sponsored items|browse recently viewed items|view super discounts|\bGO\b/i;
  function scan(doc){
    for(const frame of doc.querySelectorAll("iframe")){
      if(!visible(frame) || !frame.contentDocument)continue;
      const found=scan(frame.contentDocument);
      if(found && found.state!=="menu")return found;
    }
    const view=doc.defaultView;
    // Both layers have the same instruction. Start at the inner meter, never the GO badge.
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
        let scroll, lastCard;
        for(const photo of root.querySelectorAll('img,[style*="background"],[role="img"],a[href*="/item/"],a[href*="/i/"],[data-product-id],[data-item-id]')){
          if(!visible(photo) || photo.closest('button,[role="button"],[disabled],[aria-disabled="true"],[inert]'))continue;
          if(photo.querySelector('img'))continue;
          const r=photo.getBoundingClientRect();
          if(r.width<64 || r.height<64 || r.width>view.innerWidth*.8 || r.top<meter.getBoundingClientRect().bottom)continue;
          const link=photo.closest("a[href]");
          if(link && !/^https:\/\/([^.\/]+\.)*aliexpress\.com\/(?:item|i)\//i.test(link.href))continue;
          const holder=photo.closest("[data-product-id],[data-item-id]");
          let key=holder && (holder.dataset.productId || holder.dataset.itemId);
          if(!key && link)key=(link.pathname.match(/\/(?:item|i)\/(\d+)/)||[])[1];
          if(!key){
            // Image-only cards with delegated taps have no link. Require product metadata nearby.
            let card=photo.parentElement;
            while(card && card!==root && card.getBoundingClientRect().width<view.innerWidth*.85){
              if(/\bsold\b|[₪$€£]\s*\d|extra\s*\d+%/i.test(text(card)))break;
              card=card.parentElement;
            }
            if(!card || card===root || card.getBoundingClientRect().width>=view.innerWidth*.85)continue;
            const bg=view.getComputedStyle(photo).backgroundImage;
            const src=photo.currentSrc || photo.src || (bg.match(/^url\(["']?([^"')]+)/)||[])[1];
            if(!src || !/^https:/.test(src))continue;
            key="img:"+new URL(src).pathname.replace(/(\.(?:jpg|png|jpeg|webp))_.*/i,"$1");
          }
          lastCard=photo;
          if(seen.includes(key))continue;
          const hit=doc.elementFromPoint(r.left+r.width/2,r.top+r.height/2);
          if(!hit || !photo.contains(hit)){scroll=scroll||photo;continue;}
          photo.click();
          return {state:"opened",progress,key};
        }
        if(scroll){scroll.scrollIntoView({block:"center",behavior:"instant"});return {state:"scrolling",progress};}
        // If only the first row has rendered, reveal the next batch inside the popup.
        if(lastCard){
          for(let box=lastCard.parentElement;box && box!==doc.body;box=box.parentElement){
            if(box.scrollHeight>box.clientHeight+box.scrollTop+2 && /auto|scroll/.test(view.getComputedStyle(box).overflowY)){
              box.scrollTop+=Math.max(120,box.clientHeight*0.6);
              return {state:"scrolling",progress};
            }
          }
        }
        if(root===doc.body)break;
      }
    }
    const body=doc.body?text(doc.body):"";
    if(previous>=2 && /\bnext round\b/i.test(body) && !menu.test(body))return {state:"transition"};
    return {state:menu.test(body)?"menu":"loading"};
  }
  return scan(document);
})($SEEN,$PREVIOUS,$WAITING)
