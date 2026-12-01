(function () {
  const visible = el => el && el.getBoundingClientRect().width > 0 && getComputedStyle(el).visibility !== 'hidden';
  if (/(?:captcha|punish|challenge)/i.test(location.pathname) || visible(document.querySelector('iframe[src*="captcha"], #nocaptcha, #nc_1_wrapper'))) return 'verify';
  if (location.hostname === 'login.aliexpress.com' || /\/login\b/i.test(location.pathname) || visible(document.querySelector('input[type=password]'))) return 'auth';
  if (location.protocol !== 'https:' || !/(^|\.)aliexpress\.com$/.test(location.hostname) || !/^\/p\/coin-index\//.test(location.pathname)) return 'wait';
  if (accountOnly && visible(document.querySelector('[class*="aecoin-today-checked-"],[class*="aecoin-isTodayChecked-"],[class*="aecoin-today-unchecked-"]'))) return 'connected';
  if (accountOnly) return 'wait';
  const confirmed = document.querySelector('[class*="aecoin-today-checked-"], [class*="aecoin-isTodayChecked-"]');
  if (visible(confirmed)) return 'confirmed';
  if (window.coinPocketPressed) return 'wait';
  const target = Array.from(document.querySelectorAll('#signButton,[class*="aecoin-signButton-"],[class*="aecoin-checkInButton-"],[class*="aecoin-CheckInButton-"],button,[role="button"]')).find(el => visible(el) && !el.disabled && el.getAttribute('aria-disabled') !== 'true' && /^(collect|check[ -]?in|claim|איסוף|אסוף|איסוף יומי|איסוף מטבעות|אספו)(?:\s*\+?\d+)?(?:\s*(coins?|מטבעות))?$/i.test(el.textContent.trim()));
  if (target) { window.coinPocketPressed = true; target.click(); return 'pressed'; }
  return 'wait';
})();