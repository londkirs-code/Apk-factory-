// Only interact with a task-specific free control on the destination page.
(function(kind){
  if(location.protocol!=='https:' || !/(^|\.)aliexpress\.com$/i.test(location.hostname) ||
     /login|captcha|challenge|checkout|payment|\/item\//i.test(location.pathname) ||
     !document.body || document.querySelector('input[type=password],iframe[src*=captcha]'))return 'wait';
  const visible=el=>el.getClientRects().length && getComputedStyle(el).visibility!=='hidden' &&
    !el.closest('[disabled],[inert],[aria-disabled=true]');
  const text=el=>(el.innerText || el.getAttribute('aria-label') || '').trim().replace(/\s+/g,' ');
  const body=text(document.body);
  if(!body || /^loading[.… ]*$/i.test(body) || (/\/p\/coin-index\//.test(location.pathname) &&
      /earn more coins/i.test(body)))return 'wait';
  if(kind==='visit')return 'ready';
  const buttons=Array.from(document.querySelectorAll('button,[role=button],[class*="button" i],[class*="btn" i]')).filter(visible);
  if(kind==='water'){
    if(!/prize[ -]?land/i.test(location.pathname+' '+body))return 'wait';
    const water=buttons.find(el=>/^(?:water|water once|add water|water x1|השקה)$/i.test(text(el)) &&
      !/buy|purchase|payment|order now|[$₪€]/i.test(text(el.parentElement)));
    if(!water)return 'wait';
    water.click();return 'watered';
  }
  if(kind!=='search')return 'wait';
  const search=Array.from(document.querySelectorAll('input[type=search],input[placeholder*="search" i],input[name="SearchText"]')).find(visible);
  if(!search || search.readOnly || /\/p\/coin-index\//.test(location.pathname))return 'wait';
  const form=search.form;
  const container=form || search.parentElement;
  const submit=buttons.find(el=>container.contains(el) && /^(search|חיפוש)$/i.test(text(el)));
  if(!submit && !(form && form.method.toLowerCase()==='get' && /search|wholesale/i.test(form.action) &&
      new URL(form.action).origin===location.origin && form.requestSubmit))return 'wait';
  Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(search,'phone case');
  search.dispatchEvent(new Event('input',{bubbles:true}));
  if(submit)submit.click();else form.requestSubmit();
  return 'searched';
})($KIND)
