// Called in the signed-in history WebView; the site's filter owns the transaction list.
(function selectSection(index) {
  const names = [
    ['All','הכל','הכול'], ['Earned','התקבלו','נצברו'], ['Used','נוצלו','בשימוש'], ['Expired','פג תוקף','פגו תוקף']
  ];
  const docs = [document];
  for (const frame of document.querySelectorAll('iframe')) {
    try { if (frame.contentDocument) docs.push(frame.contentDocument); } catch (_) {}
  }
  const visible = el => el.getClientRects().length && el.ownerDocument.defaultView.getComputedStyle(el).visibility !== 'hidden';
  const text = el => (el.innerText || el.textContent || '').trim();
  for (const doc of docs) {
    if (!doc.body) continue;
    const nodes = Array.from(doc.querySelectorAll('[role="tab"],button,a,span,div')).filter(el =>
      el.childElementCount < 2 && visible(el) && text(el).length < 16);
    const tabs = names.map(labels => nodes.find(el => labels.includes(text(el))));
    if (tabs.every(Boolean)) {
      const tab = tabs[index];
      tab.scrollIntoView({block:'start'});
      tab.click();
      return 'selected';
    }
  }
  if (!document.body) return 'wait';
  if (/^AliExpress\s*(?:log in|sign in)$/i.test(document.body.innerText.trim()) ||
      location.hostname === 'login.aliexpress.com') return 'login';
  if (!/^\/p\/coin-index\//.test(location.pathname) || window.coinHistoryOpened) return 'wait';
  let balance = Array.from(document.querySelectorAll('.mycoin-content-right-money,[data-testid="coin-balance"],[class*="aecoin-coinBalance-"]')).find(visible);
  if (!balance) {
    // The mobile header shows a number and a chevron immediately above "worth".
    balance=Array.from(document.querySelectorAll('div,span,a,button')).find(el =>
      visible(el) && /^[\d,\s]+[>›❯]$/.test(text(el)) && !el.closest('[role="tablist"]'));
    if (!balance) {
      const worth=Array.from(document.querySelectorAll('div,span')).find(el =>
        el.childElementCount<2 && visible(el) && /^(?:worth|שווי)\s*[₪$€£\d]/i.test(text(el)));
      const previous=worth && worth.previousElementSibling;
      if(previous && visible(previous) && /^[\d,\s>›❯]+$/.test(text(previous))) balance=previous;
    }
  }
  if (balance) {
    const link=balance.closest('a,button,[role="button"]') || balance.parentElement;
    if (link && link!==document.body) {
      window.coinHistoryOpened=true;
      const sibling=balance.nextElementSibling;
      const arrow=sibling && visible(sibling) && (/^[>›❯]$/.test(text(sibling)) ||
        (/arrow|chevron/i.test(sibling.getAttribute('class') || '') && !text(sibling)));
      const target=arrow?sibling:(balance.querySelector('a,button,[role="button"]') || balance);
      target.click();
    }
  }
  return 'wait';
})
