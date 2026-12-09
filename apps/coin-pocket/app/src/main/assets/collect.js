(function () {
  const visible = el => el && el.getBoundingClientRect().width > 0 && getComputedStyle(el).visibility !== 'hidden';
  if (/(?:captcha|punish|challenge)/i.test(location.pathname) || visible(document.querySelector('iframe[src*="captcha"], #nocaptcha, #nc_1_wrapper'))) return 'verify';
  if (location.hostname === 'login.aliexpress.com' || /\/login\b/i.test(location.pathname) || visible(document.querySelector('input[type=password]'))) return 'auth';
  if (location.protocol !== 'https:' || !/(^|\.)aliexpress\.com$/.test(location.hostname) || !/^\/p\/coin-index\//.test(location.pathname)) return 'wait';
  const data=window.coinMetrics||{};
  const firstVisible = selector => Array.from(document.querySelectorAll(selector)).find(visible);
  const confirmed = firstVisible('[class*="aecoin-today-checked-"], [class*="aecoin-isTodayChecked-"]');
  // Some guest sessions stay on coin-index and render only a branded login gate.
  const loginLabel=/^(?:log\s*in|sign\s*in|התחברות|היכנסו|כניסה לחשבון)$/i;
  const normalize=value=>(value||'').replace(/[\u200e\u200f\u061c]/g,'').trim().replace(/\s+/g,' ');
  const gateText=normalize(document.body && document.body.innerText);
  const shortGate=loginLabel.test(gateText.replace(/^AliExpress\s*/i,''));
  const loginControl=Array.from(document.querySelectorAll('button,a,[role="button"],input[type="button"],input[type="submit"],[class*="login" i],[class*="sign-in" i]')).some(el=>
    visible(el) && !el.closest('header,nav,footer,[role="navigation"]') &&
    [el.innerText,el.value,el.getAttribute('aria-label')].some(label=>loginLabel.test(normalize(label))));
  if(shortGate || (loginControl && !confirmed && !firstVisible('#signButton,[class*="aecoin-today-unchecked-"],[class*="aecoin-signButton-"]')))return 'auth';
  const isConfirmed=data.claimed===true || visible(confirmed);
  // The separate task gives a bonus; it does not confirm the main daily collection.
  if(checkInAllowed && (isConfirmed || accountOnly)){
    const rewardLabel=/^\+\s*[1-9]\d{0,3}(?:\s*(?:coins?|מטבעות))?$/i;
    const taskLabels=Array.from(document.querySelectorAll('span,div,p')).filter(el=>
      el.childElementCount===0 && visible(el) && /^Daily check[-‑– ]in$/i.test(normalize(el.innerText)));
    for(const label of taskLabels){
      let row=label.parentElement;
      for(let level=0;row && level<5 && row!==document.body;level++,row=row.parentElement){
        const rowText=normalize(row.innerText);
        if(!/^Daily check[-‑– ]in\s*\+\s*[1-9]\d{0,3}(?:\s*(?:coins?|מטבעות))?$/i.test(rowText))continue;
        const button=Array.from(row.querySelectorAll('button,[role="button"],[class*="button" i],[class*="reward" i]')).find(el=>
          visible(el) && !el.closest('[disabled],[aria-disabled="true"]') &&
          !/disabled|claimed|completed/i.test(String(el.className)) &&
          rewardLabel.test(normalize(el.innerText || el.getAttribute('aria-label'))));
        if(button && getComputedStyle(button).pointerEvents!=='none'){
          button.click();
          return 'check-in-pressed';
        }
      }
    }
  }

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
    const daily=page.split(/Daily coins|מטבעות יומיים/i)[1] || page;
    const today=daily.match(/(?:\bToday\b|היום)\s*[✓✔✅]?\s*(\+\s*\d{1,9})(?=\s|$)/i);
    const tomorrow=daily.match(/(?:\bTomorrow\b|מחר(?!תיים))\s*\+?\s*(\d{1,9})(?=\s|$)/i);
    // Use consecutive cards following Tomorrow within the daily rewards strip.
    const explicitFollowing=daily.match(/(?:\bDay after tomorrow\b|מחרתיים)\s*[:·-]?\s*\+?\s*(\d{1,9})(?=\s|$)/i);
    const followingCards=tomorrow ? daily.slice(tomorrow.index+tomorrow[0].length)
      .split(/Daily check[-‑– ]in|Explore sponsored items|מטבעות יומיים/i,1)[0] : '';
    const following=explicitFollowing || followingCards.match(/(?:\bDay\s*|יום\s*)(\d{1,3})\s*[:·-]?\s*\+?\s+(\d{1,9})(?=\s|$)/i);
    const followingAmount=following ? Number(following[explicitFollowing?1:2]) : null;
    const numberedCards=Array.from(followingCards.matchAll(/(?:\bDay\s*|יום\s*)(\d{1,3})\s*[:·-]?\s*\+?\s+(\d{1,9})(?=\s|$)/gi));
    const thirdFuture=numberedCards.length>=2 && Number(numberedCards[1][1])===Number(numberedCards[0][1])+1
      ?Number(numberedCards[1][2]):null;
    const current=daily.match(/(?:\bToday\b|היום)\s*[✓✔✅]?\s*\+?\s*(\d{1,9})(?=\s|$)/i);

    const checkedText=confirmed && confirmed.innerText && confirmed.innerText.match(/\+\s*(\d{1,9})\b/);
    const wallet=readWallet();
    const match=page.match(/(\d{1,4})\s*(?:ימים ברצף|consecutive days|days in a row|days? streak)/i) || page.match(/(?:רצף של|streak of)\s*(\d{1,4})/i);
    const balance=wallet?wallet.balance:null;
    const streak=data.streak!=null?data.streak:match?Number(match[1]):null;
    const forecast=[current?Number(current[1]):null,tomorrow?Number(tomorrow[1]):null,followingAmount,thirdFuture]
      .map((value,i)=>value==null?(data.forecast||[])[i]:value);
    // Some layouts name every future card by its streak day rather than "Tomorrow".
    if(streak>0 && (isConfirmed || tomorrow)){
      const cards=page.split(/(?:days? streak|ימים ברצף|Explore sponsored items|Daily check-in)/i)[0];
      const pattern=/(?:\bDay\s*|יום\s*)(\d{1,3})\s*[:·-]?\s*\+?\s+(\d{1,9})(?=\s|$)/gi;
      let card;
      while((card=pattern.exec(cards))){
        const offset=Number(card[1])-streak-(isConfirmed?0:1);
        if((offset===1 || offset===2) && forecast[offset]==null)forecast[offset]=Number(card[2]);
      }
    }
    if(!linked && balance==null)return 'wait';
    const amount=today?number(today[1].replace(/\s/g,'')):checkedText?number(checkedText[1]):null;
    return {state:isConfirmed?'confirmed':'connected', forecast:forecast,reward:isConfirmed?(amount!=null?amount:data.reward!=null?data.reward:window.coinPocketExpectedReward):null,balance:balance,worth:wallet?wallet.worth:null,streak:streak};
    } catch (e) { return isConfirmed?'confirmed':linked?'connected':'wait'; }
  }
  let daily = firstVisible('[class*="aecoin-today-unchecked-"], [class*="aecoin-dailyCoins-"], [data-testid="daily-check-in"]');
  if (!daily) {
    const heading=Array.from(document.querySelectorAll('h1,h2,h3,h4,[role="heading"]')).find(el =>
      visible(el) && /^(?:daily coins|מטבעות יומיים)$/i.test(el.textContent.trim()));
    if (heading) daily=heading.closest('section,article,[role="region"]') || heading.parentElement;
    if (daily===document.body) daily=null;
  }
  const dedicated = '#signButton,[class*="aecoin-signButton-"],[class*="aecoin-checkInButton-"],[class*="aecoin-CheckInButton-"]';
  const usable = el => visible(el) && !el.disabled && el.getAttribute('aria-disabled') !== 'true';
  let target = Array.from(document.querySelectorAll(dedicated)).find(usable);
  if (!target && daily) {
    const buttons = [daily, ...daily.querySelectorAll('button,[role="button"]')];
    target = buttons.find(el => usable(el) && /^(?:collect(?: now)?|check[ -]?in|claim(?: now)?|אסוף(?: עכשיו)?|איסוף(?: יומי| מטבעות)?|לאסוף|לאיסוף|אספו)(?:\s*\+?\d+)?(?:\s*(?:coins?|מטבעות))?$/i.test(el.textContent.trim()));
  }
  if (target && !window.coinPocketPressed) {
    const label = (target.textContent.trim() || target.getAttribute('aria-label') || 'כפתור האיסוף היומי').slice(0,80);
    const amount=label.match(/\+(\d{1,7})/);
    if(amount)window.coinPocketExpectedReward=Number(amount[1]);
    let wallet;
    try { wallet=readWallet(); } catch (_) {}
    window.coinPocketPressed=true;
    target.click();
    return {state:'pressed',label,baseline:wallet && wallet.balance,baselineWorth:wallet && wallet.worth,expected:window.coinPocketExpectedReward};
  }
  return {state:'waiting',daily:!!daily || /Daily coins|מטבעות יומיים/i.test(document.body && document.body.innerText || '')};
})();
