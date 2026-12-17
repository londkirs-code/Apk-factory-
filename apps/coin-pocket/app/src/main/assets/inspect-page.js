(function(){
  if(location.protocol!=='https:' || !/(^|\.)aliexpress\.com$/i.test(location.hostname) ||
     !/^\/p\/coin-(?:pc-)?index\//.test(location.pathname))return {privatePage:true};
  const body=document.body;
  const text=(body && body.innerText || '').replace(/[\u200b-\u200f\ufeff\u061c]/g,'').trim();
  const protectedPage=Array.from(document.querySelectorAll('input[type=password],iframe[src*="captcha"],#nocaptcha,#nc_1_wrapper,input[autocomplete="one-time-code"]')).some(el=>{
    const r=el.getBoundingClientRect();
    return r.width>0 && r.height>0 && getComputedStyle(el).visibility!=='hidden';
  }) || /(?:verification code|קוד אימות)/i.test(text.slice(0,180));
  if(protectedPage)return {privatePage:true};
  const blank=!/[a-z0-9א-ת\u3400-\u9fff]/i.test(text) || /^(?:loading|טוען)[.… ]*$/i.test(text);
  const filtered=text.replace(/0\s*1\s*2\s*3\s*4\s*5\s*6\s*7\s*8\s*9/g,'\n');
  const loadingDigits=filtered!==text && !/[a-zא-ת]{2,}/i.test(filtered.replace(/coins|us/ig,''));
  const lines=filtered.split(/\n+/).map(t=>t.trim()).filter(t=>t && t.length<120 &&
    /coins?|check[ -]?in|collect|streak|today|tomorrow|worth|מטבעות|איסוף|אסוף|≈|₪|\$|^\+?\d{1,7}$|^go$|^claim$|^done$/i.test(t) &&
    !/@|\d{8}|https?:/i.test(t)).slice(0,24);
  if(filtered!==text)lines.unshift('מונה מונפש · ספרות הגלילה סוננו');
  return {blank:blank || loadingDigits,chars:text.length,lines:lines.join(' · '),frames:document.querySelectorAll('iframe').length};
})();
