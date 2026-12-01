(function () {
  if (document.querySelector('input[type=password], iframe[src*="captcha"]') || /(?:captcha|punish|\/login\b)/i.test(location.pathname)) return 'auth';
  if (location.protocol !== 'https:' || !/(^|\.)aliexpress\.com$/.test(location.hostname) || !/^\/p\/coin-index\//.test(location.pathname)) return 'wait';
  const visible = el => el && el.getBoundingClientRect().width > 0 && getComputedStyle(el).visibility !== 'hidden';
  const confirmed = document.querySelector('[class*="aecoin-today-checked-"], [class*="aecoin-isTodayChecked-"]');
  if (visible(confirmed)) return 'confirmed';
  if (window.coinPocketPressed) return 'wait';
  const target = Array.from(document.querySelectorAll('#signButton,[class*="aecoin-signButton-"],[class*="aecoin-checkInButton-"],[class*="aecoin-CheckInButton-"],button,[role="button"]')).find(el => visible(el) && !el.disabled && el.getAttribute('aria-disabled') !== 'true' && /^(collect|check[ -]?in|claim|איסוף|אסוף|איסוף יומי|איסוף מטבעות|אספו)(?:\s*\+?\d+)?(?:\s*(coins?|מטבעות))?$/i.test(el.textContent.trim()));
  if (target) { window.coinPocketPressed = true; target.click(); return 'pressed'; }
  return 'wait';
})();