(function(){
  if(location.protocol!=='https:' || !/(^|\.)aliexpress\.com$/i.test(location.hostname) ||
     !/^\/p\/coin-(?:pc-)?index(?:\/|$)/i.test(location.pathname))return null;
  function number(value){
    const text=String(value==null?'':value).replace(/[\u200e\u200f]/g,'').trim();
    if(!/^(?:\d{1,9}|\d{1,3}(?:[,\u00a0\u202f ]\d{3}){1,2})$/.test(text))return null;
    return Number(text.replace(/[,\u00a0\u202f ]/g,''));
  }
  const wire=window.coinMetrics && number(window.coinMetrics.balance);
  if(wire!=null)return wire;
  for(const node of document.querySelectorAll('.mycoin-content-right-money,[data-testid="coin-balance"],[class*="aecoin-coinBalance-"]')){
    if(!node.getBoundingClientRect().width || getComputedStyle(node).visibility==='hidden')continue;
    for(const value of [node.getAttribute('aria-valuenow'),node.getAttribute('aria-label'),node.getAttribute('title'),node.innerText]){
      const balance=number(value);if(balance!==null)return balance;
    }
  }
  const lines=(document.body?document.body.innerText:'').split(/\n/).map(s=>s.trim()).filter(Boolean);
  const label=/^(?:my coins|coin balance|your coin balance|available coins|המטבעות שלי|יתרת המטבעות שלי|יתרת מטבעות|יתרת המטבעות)\s*[:：]?\s*$/i;
  for(let i=0;i<lines.length;i++){
    if(label.test(lines[i])){
      const balance=number(lines[i+1]);if(balance!==null)return balance;
    }
    const fields=lines[i].split(/[:：]/);
    if(fields.length===2 && label.test(fields[0])){const balance=number(fields[1]);if(balance!==null)return balance;}
  }
  return null;
})();