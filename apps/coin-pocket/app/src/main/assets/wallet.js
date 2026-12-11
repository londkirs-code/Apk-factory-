(function(){
  if(location.protocol!=='https:' || !/(^|\.)aliexpress\.com$/i.test(location.hostname) ||
     !/^\/p\/coin-(?:pc-)?index(?:\/|$)/i.test(location.pathname))return null;
  function number(value){
    const text=String(value==null?'':value).replace(/[\u200e\u200f]/g,'').trim();
    if(!/^(?:\d{1,9}|\d{1,3}(?:[,\u00a0\u202f ]\d{3}){1,2})$/.test(text))return null;
    return Number(text.replace(/[,\u00a0\u202f ]/g,''));
  }
  const page=((document.body && document.body.innerText) || '').replace(/[\u200e\u200f\u061c]/g,'');
  const header=page.split(/Coins helped you save|Daily coins|מטבעות יומיים/i)[0];
  const money=header.match(/(?:worth|שווי(?: של)?)\s*((?:[₪$€£¥₹₽₺₩]|[A-Z]{3}\b)\s*\d+(?:[.,]\d+)*|\d+(?:[.,]\d+)*\s*(?:[₪$€£¥₹₽₺₩]|[A-Z]{3}\b))/i);
  // The compact Coins header places the amount and the currency on one line.
  const compact=header.match(/(?:\bCoins\b|מטבעות)\s*[\n\s]*([\d,\u00a0\u202f ]{1,16})\s*[≈~≃]\s*([₪$€£¥₹₽₺₩]\s*\d+(?:[.,]\d+)*)/i);
  if(compact){
    const count=number(compact[1]);
    if(count!==null && (count>0 || !/[1-9]/.test(compact[2])))return {balance:count,worth:compact[2]};
  }
  const worth=money?money[1]:null;
  // Read the visible digit in each clipped column of an animated counter.
  function renderedCount(){
    const walker=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT);
    const digits=[];
    const range=document.createRange();
    for(let node=walker.nextNode();node;node=walker.nextNode()){
      if(/worth|שווי/i.test(node.data))break;
      if(!/^\s*[\d,\s]+\s*$/.test(node.data))continue;
      for(let i=0;i<node.length;i++){
        if(!/\d/.test(node.data[i]))continue;
        range.setStart(node,i);range.setEnd(node,i+1);
        const rect=range.getBoundingClientRect();
        if(!rect.width || !rect.height)continue;
        const x=rect.left+rect.width/2,y=rect.top+rect.height/2;
        let shown=true;
        for(let el=node.parentElement;el;el=el.parentElement){
          const style=getComputedStyle(el), box=el.getBoundingClientRect();
          if(style.visibility==='hidden' || Number(style.opacity)===0 ||
            (style.overflowY!=='visible' && (y<box.top || y>=box.bottom)) ||
            (style.overflowX!=='visible' && (x<box.left || x>=box.right))){shown=false;break;}
        }
        if(shown)digits.push({x,y,height:rect.height,digit:node.data[i]});
        if(digits.length>20)return null;
      }
    }
    if(!digits.length)return null;
    const last=digits[digits.length-1];
    const line=digits.filter(d=>Math.abs(d.y-last.y)<last.height/3).sort((a,b)=>a.x-b.x);
    return number(line.map(d=>d.digit).join(''));
  }
  const result=count=>{
    if(count==null || (count===0 && worth && /[1-9]/.test(worth)))return null;
    return {balance:count,worth};
  };
  if(money){
    const before=header.slice(0,money.index).replace(/^[\s\S]*(?:\bCoins\b|מטבעות)/i,'').trim();
    const plain=before.match(/^(\d{1,9}|\d{1,3}(?:,\d{3})+)\s*[>›❯]?$/);
    if(plain && result(number(plain[1])))return result(number(plain[1]));
    const wire=number(window.coinMetrics && window.coinMetrics.balance);
    if(result(wire))return result(wire);
    const visible=renderedCount();
    if(result(visible))return result(visible);
  }
  const wire=number(window.coinMetrics && window.coinMetrics.balance);
  if(result(wire))return result(wire);
  for(const node of document.querySelectorAll('.mycoin-content-right-money,[data-testid="coin-balance"],[class*="aecoin-coinBalance-"]')){
    if(!node.getBoundingClientRect().width || getComputedStyle(node).visibility==='hidden')continue;
    for(const value of [node.getAttribute('aria-valuenow'),node.getAttribute('aria-label'),node.getAttribute('title'),node.innerText]){
      const balance=number(value);if(result(balance))return result(balance);
    }
  }
  const lines=(document.body?document.body.innerText:'').split(/\n/).map(s=>s.trim()).filter(Boolean);
  const label=/^(?:my coins|coin balance|your coin balance|available coins|המטבעות שלי|יתרת המטבעות שלי|יתרת מטבעות|יתרת המטבעות)\s*[:：]?\s*$/i;
  for(let i=0;i<lines.length;i++){
    if(label.test(lines[i])){
      const balance=number(lines[i+1]);if(result(balance))return result(balance);
    }
    const fields=lines[i].split(/[:：]/);
    if(fields.length===2 && label.test(fields[0])){const balance=number(fields[1]);if(result(balance))return result(balance);}
  }
  return null;
})();