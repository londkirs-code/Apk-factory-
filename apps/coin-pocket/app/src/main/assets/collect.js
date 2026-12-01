(function () {
  const visible = el => el && el.getBoundingClientRect().width > 0 && getComputedStyle(el).visibility !== 'hidden';
  if (/(?:captcha|punish|challenge)/i.test(location.pathname) || visible(document.querySelector('iframe[src*="captcha"], #nocaptcha, #nc_1_wrapper'))) return 'verify';
  if (location.hostname === 'login.aliexpress.com' || /\/login\b/i.test(location.pathname) || visible(document.querySelector('input[type=password]'))) return 'auth';
  if (location.protocol !== 'https:' || !/(^|\.)aliexpress\.com$/.test(location.hostname) || !/^\/p\/coin-index\//.test(location.pathname)) return 'wait';
  if (accountOnly && visible(document.querySelector('[class*="aecoin-today-checked-"],[class*="aecoin-isTodayChecked-"],[class*="aecoin-today-unchecked-"]'))) return 'connected';
  if (accountOnly) return 'wait';
  const confirmed = document.querySelector('[class*="aecoin-today-checked-"], [class*="aecoin-isTodayChecked-"]');
  if (visible(confirmed)) {
    const number = text => {
      const m = (text || '').trim().match(/^\+?(\d{1,9}|\d{1,3}(?:,\d{3}){1,2})(?:\s*(?:coins?|מטבעות))?$/i);
      return m ? Number(m[1].replace(/,/g,'')) : null;
    };
    const rewardText = (confirmed.innerText || '').split('\n').map(s=>s.trim()).find(s=>/^\+\d/.test(s));
    const total = document.querySelector('.mycoin-content-right-money,[class*="aecoin-coinBalance-"],[data-testid="coin-balance"]');
    return {state:'confirmed', reward:number(rewardText) !== null ? number(rewardText) : (window.coinPocketExpectedReward || null), balance:visible(total)?number(total.innerText):null};
  }
  if (window.coinPocketPressed) return 'wait';
  const target = Array.from(document.querySelectorAll('#signButton,[class*="aecoin-signButton-"],[class*="aecoin-checkInButton-"],[class*="aecoin-CheckInButton-"],button,[role="button"]')).find(el => visible(el) && !el.disabled && el.getAttribute('aria-disabled') !== 'true' && /^(collect|check[ -]?in|claim|איסוף|אסוף|איסוף יומי|איסוף מטבעות|אספו)(?:\s*\+?\d+)?(?:\s*(coins?|מטבעות))?$/i.test(el.textContent.trim()));
  if (target) {
    const amount=target.textContent.trim().match(/\+(\d{1,7})(?:\s*(?:coins?|מטבעות))?$/i);
    if(amount)window.coinPocketExpectedReward=Number(amount[1]);
    window.coinPocketPressed = true; target.click(); return 'pressed'; }
  return 'wait';
})();