(function () {
  const visible = el => el && el.getBoundingClientRect().width > 0 && getComputedStyle(el).visibility !== 'hidden';
  if (/(?:captcha|punish|challenge)/i.test(location.pathname) || visible(document.querySelector('iframe[src*="captcha"], #nocaptcha, #nc_1_wrapper'))) return 'verify';
  if (location.hostname === 'login.aliexpress.com' || /\/login\b/i.test(location.pathname) || visible(document.querySelector('input[type=password]'))) return 'auth';
  if (location.protocol !== 'https:' || !/(^|\.)aliexpress\.com$/.test(location.hostname) || !/^\/p\/coin-index\//.test(location.pathname)) return 'wait';
  const data=window.coinMetrics||{};
  const firstVisible = selector => Array.from(document.querySelectorAll(selector)).find(visible);
  const confirmed = firstVisible('[class*="aecoin-today-checked-"], [class*="aecoin-isTodayChecked-"]');
  const isConfirmed=data.claimed===true || visible(confirmed);
  if (isConfirmed || accountOnly) {
    // Capture the basic state before touching optional page fields.
    const linked=isConfirmed || !!firstVisible('[class*="aecoin-today-unchecked-"]');
    try {
    const number = text => {
      const m = (text || '').trim().match(/^\+?(\d{1,9}|\d{1,3}(?:,\d{3}){1,2})(?:\s*(?:coins?|מטבעות))?$/i);
      return m ? Number(m[1].replace(/,/g,'')) : null;
    };
    const page=(document.body.innerText || '').replace(/[\u200e\u200f\u061c]/g,'').replace(/\s+/g,' ').trim();
    // The wallet's worth precedes the savings heading. Tomorrow's worth is inside Daily coins.
    const header=page.split(/Coins helped you save|Daily coins|מטבעות יומיים/i)[0];
    const wallet=header.match(/(?:^|[^\d.,+])(\d{1,3}(?:,\d{3})+|\d{1,9})\s*[>›❯]?\s*(?:worth|שווי(?: של)?)\s*((?:(?:[A-Z]{3}|[₪$€£¥₹₽₺₩])\s*[\d]+(?:[.,]\d+)*|[\d]+(?:[.,]\d+)*\s*(?:[A-Z]{3}|[₪$€£¥₹₽₺₩])))/i);
    const daily=page.split(/Daily coins|מטבעות יומיים/i)[1] || '';
    const today=daily.match(/(?:\bToday\b|היום)\s*[✓✔✅]?\s*(\+\s*\d{1,9})(?=\s|$)/i);
    const checkedText=confirmed && confirmed.innerText && confirmed.innerText.match(/\+\s*(\d{1,9})\b/);
    const total=firstVisible('.mycoin-content-right-money,[class*="aecoin-coinBalance-"],[data-testid="coin-balance"]');
    const match=page.match(/(\d{1,4})\s*(?:ימים ברצף|consecutive days|days in a row|days? streak)/i) || page.match(/(?:רצף של|streak of)\s*(\d{1,4})/i);
    const balance=wallet?number(wallet[1]):data.balance!=null?data.balance:total?number(total.innerText):null;
    const streak=data.streak!=null?data.streak:match?Number(match[1]):null;
    if(!linked && balance==null)return 'wait';
    const amount=today?number(today[1].replace(/\s/g,'')):checkedText?number(checkedText[1]):null;
    return {state:isConfirmed?'confirmed':'connected', reward:isConfirmed?(amount!=null?amount:data.reward!=null?data.reward:window.coinPocketExpectedReward):null,balance:balance,worth:wallet?wallet[2]:null,streak:streak};
    } catch (e) { return isConfirmed?'confirmed':linked?'connected':'wait'; }
  }
  if (window.coinPocketPressed) return 'wait';
  const target = Array.from(document.querySelectorAll('#signButton,[class*="aecoin-signButton-"],[class*="aecoin-checkInButton-"],[class*="aecoin-CheckInButton-"],button,[role="button"]')).find(el => visible(el) && !el.disabled && el.getAttribute('aria-disabled') !== 'true' && /^(collect|check[ -]?in|claim|לאיסוף|לאסוף|איסוף|אסוף|איסוף יומי|איסוף מטבעות|אספו)(?:\s*\+?\d+)?(?:\s*(coins?|מטבעות))?$/i.test(el.textContent.trim()));
  if (target) {
    const amount=target.textContent.trim().match(/\+(\d{1,7})(?:\s*(?:coins?|מטבעות))?$/i);
    if(amount)window.coinPocketExpectedReward=Number(amount[1]);
    window.coinPocketPressed = true; target.click(); return 'pressed'; }
  return 'wait';
})();