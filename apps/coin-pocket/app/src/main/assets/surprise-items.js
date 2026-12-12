(function(seen, allowTap){
  if(location.protocol!=="https:" || !/(^|\.)aliexpress\.com$/i.test(location.hostname))return null;
  if(/\/(?:item|i)\//i.test(location.pathname))return {state:"product"};
  const text=value=>(value||"").replace(/\s+/g," ").trim();
  const visible=el=>el.getClientRects().length>0 && getComputedStyle(el).visibility!=="hidden";
  const labels=Array.from(document.querySelectorAll("h1,h2,h3,div,span,p"));
  const transition=labels.find(el=>visible(el) && /^Next round$/i.test(text(el.innerText)));
  if(transition)return {state:"transition"};
  // The rewards menu itself contains the instructions, but no task products.
  const instruction=labels.filter(el=>visible(el) && /(?:tap|view|browse)\s*3\s*(?:items|products)\b/i.test(text(el.innerText)))
    .sort((a,b)=>text(a.innerText).length-text(b.innerText).length)[0];
  if(!instruction)return null;
  const selector='a[href*="/item/"],[data-product-id],[data-item-id],a[href*="/i/"]';
  let list=instruction, progress=null;
  for(let depth=0;list && depth<10;depth++,list=list.parentElement){
    const contents=text(list.innerText);
    if(/explore sponsored items|browse recently viewed items|earn more coins/i.test(contents))return {state:"menu"};
    const match=contents.match(/(?:^|\D)([0-3])\s*\/\s*3(?!\d)/);
    if(match)progress=Number(match[1]);
    if(progress===3 || (progress!=null && list.querySelector(selector)))break;
  }
  if(!list || progress==null)return {state:"loading"};
  if(progress===3)return {state:"complete",progress};
  if(!allowTap)return {state:"progress",progress};
  const cards=Array.from(list.querySelectorAll(selector));
  let scrollable;
  for(const card of cards){
    if(!visible(card) || card.closest('[disabled],[aria-disabled="true"]'))continue;
    const link=card.matches("a[href]")?card:card.querySelector('a[href*="/item/"]');
    if(link && !/^https:\/\/([^.\/]+\.)*aliexpress\.com(?:\/|$)/i.test(link.href))continue;
    const path=link?new URL(link.href).pathname:"";
    const key=card.getAttribute("data-product-id") || card.getAttribute("data-item-id") || (path.match(/\/(?:item|i)\/(\d+)/)||[])[1];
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
