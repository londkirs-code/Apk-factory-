(function(seen, allowTap){
  if(location.protocol!=="https:" || !/(^|\.)aliexpress\.com$/i.test(location.hostname))return null;
  if(/\/item\//i.test(location.pathname))return {state:"product"};
  const text=value=>(value||"").replace(/\s+/g," ").trim();
  const visible=el=>el.getClientRects().length>0 && getComputedStyle(el).visibility!=="hidden";
  const labels=Array.from(document.querySelectorAll("h1,h2,h3,div,span,p"));
  const transition=labels.find(el=>visible(el) && /^Next round$/i.test(text(el.innerText)));
  if(transition)return {state:"transition"};
  const instruction=labels.find(el=>visible(el) && /^Tap 3 items on this page to earn \d+ coins?$/i.test(text(el.innerText)));
  if(!instruction)return null;
  let list=instruction.parentElement, progress=null;
  for(let depth=0;list && depth<7;depth++,list=list.parentElement){
    const contents=text(list.innerText);
    const match=contents.match(/(?:^|\s|\+\d+)([0-3])\s*\/\s*3(?!\d)/);
    if(match)progress=Number(match[1]);
    if(progress!=null && list.querySelector('a[href*="/item/"],[data-product-id],[data-item-id]'))break;
  }
  if(!list || progress==null)return {state:"loading"};
  if(progress===3)return {state:"complete",progress};
  if(!allowTap)return {state:"progress",progress};
  const cards=Array.from(list.querySelectorAll('a[href*="/item/"],[data-product-id],[data-item-id]'));
  let scrollable;
  for(const card of cards){
    if(!visible(card) || card.closest('[disabled],[aria-disabled="true"]'))continue;
    const link=card.matches("a[href]")?card:card.querySelector('a[href*="/item/"]');
    if(link && !/^https:\/\/([^.\/]+\.)*aliexpress\.com(?:\/|$)/i.test(link.href))continue;
    const path=link?new URL(link.href).pathname:"";
    const key=card.getAttribute("data-product-id") || card.getAttribute("data-item-id") || (path.match(/\/item\/(\d+)/)||[])[1];
    if(!key || seen.includes(key))continue;
    const rect=card.getBoundingClientRect();
    if(rect.bottom<=0 || rect.top>=innerHeight){
      scrollable=scrollable||card;
      continue;
    }
    const x=Math.max(0,Math.min(innerWidth-1,rect.left+rect.width/2));
    const y=Math.max(0,Math.min(innerHeight-1,rect.top+Math.min(30,rect.height/2)));
    const hit=document.elementFromPoint(x,y);
    if(!hit || !card.contains(hit))continue;
    card.click();
    return {state:"opened",progress,key};
  }
  if(scrollable)scrollable.scrollIntoView({block:"center"});
  else {
    let scroller=cards.length?cards[0].parentElement:list;
    while(scroller && scroller!==document.body && !(/auto|scroll/.test(getComputedStyle(scroller).overflowY) && scroller.scrollHeight>scroller.clientHeight))
      scroller=scroller.parentElement;
    if(scroller && scroller!==document.body)scroller.scrollBy(0,Math.max(160,scroller.clientHeight*0.65));
    else window.scrollBy(0,Math.max(180,innerHeight*0.65));
  }
  return {state:"scrolling",progress};
})($SEEN,$TAP)
