(function(){
  if(location.protocol!=='https:' || !/(^|\.)aliexpress\.com$/i.test(location.hostname) ||
     !/^\/p\/coin-(?:pc-)?index(?:\/|$)/i.test(location.pathname))return null;
  function number(value){
    const text=String(value==null?'':value).replace(/[\u200e\u200f]/g,'').trim();
    if(!/^(?:\d{1,9}|\d{1,3}(?:[,\u00a0\u202f ]\d{3}){1,2})$/.test(text))return null;
    return Number(text.replace(/[,\u00a0\u202f ]/g,''));
  }
  const page=((document.body && document.body.innerText) || '').replace(/[\u200e\u200f\u061c]/g,'');
  const header=page.replace(/\bUS\s*(?=\$)/gi,'').split(/Coins helped you save|Daily coins|מטבעות יומיים|\bday streak\b|\bTomorrow\b|מחר|\bEarn more coins\b/i)[0];
  const countPattern='(\\d{1,3}(?:[,\\u00a0\\u202f ]\\d{3})+|\\d{1,9})';
  const currency='((?:[₪$€£¥₹₽₺₩]|[A-Z]{3}\\b)\\s*\\d+(?:[.,]\\d+)*|\\d+(?:[.,]\\d+)*\\s*(?:[₪$€£¥₹₽₺₩]|[A-Z]{3}\\b))';
  const balanceLabel='(?:\\bCoins\\b|מטבעות)';
  const compact=new RegExp(balanceLabel+'\\s*'+countPattern+'\\s*[≈~≃]\\s*'+currency,'i');
  const classic=new RegExp(balanceLabel+'\\s*'+countPattern+'\\s*[>›❯]?\\s*(?:worth|שווי(?: של)?)\\s*'+currency,'i');
  const pill=new RegExp('^'+countPattern+'\\s*[≈~≃]\\s*'+currency+'\\s*[>›❯»]?$','i');
  const result=(count,worth=null)=>{
    if(count==null || (count===0 && worth && /[1-9]/.test(worth)))return null;
    return {balance:count,worth};
  };
  const explicit=header.match(compact) || header.match(classic) ||
    (/day streak|check in today for/i.test(page) && header.trim().match(/(?:^|[^\d.,])(\d{1,9})\s*[≈~≃]\s*([₪$]\s*\d+(?:[.,]\d+)?)/));
  if(explicit){
    const pair=result(number(explicit[1]),explicit[2].includes('$')?null:explicit[2]);if(pair)return pair;
  }
  // Only accept an unlabeled compact pair from a visible control that contains the whole count and value.
  for(const node of document.querySelectorAll('a,button,[role="button"],[data-testid="coin-balance"],[class*="coinBalance" i]')){
    if(!node.getBoundingClientRect().width || getComputedStyle(node).visibility==='hidden')continue;
    const pair=(node.innerText||'').replace(/\bUS\s*(?=\$)/gi,'').trim().replace(/[\u200e\u200f\u061c]/g,'').match(pill);
    if(pair){
      const parsed=result(number(pair[1]),pair[2].includes('$')?null:pair[2]);if(parsed)return parsed;
    }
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