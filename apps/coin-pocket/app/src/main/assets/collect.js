(function () {
  const visible = el => el && el.getBoundingClientRect().width > 0 && el.getBoundingClientRect().height > 0 && getComputedStyle(el).visibility !== 'hidden';
  if (/(?:captcha|punish|challenge)/i.test(location.pathname) || visible(document.querySelector('iframe[src*="captcha"], #nocaptcha, #nc_1_wrapper'))) return 'verify';
  if (location.hostname === 'login.aliexpress.com' || /\/login\b/i.test(location.pathname) || Array.from(document.querySelectorAll('input[type=password]')).some(visible)) return 'auth';
  if (location.protocol !== 'https:' || !/(^|\.)aliexpress\.com$/.test(location.hostname) || !/^\/p\/coin-(?:pc-)?index\//.test(location.pathname)) return 'wait';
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
  const dailyControl=firstVisible('#signButton,[class*="aecoin-today-unchecked-"],[class*="aecoin-signButton-"]');
  let walletProof=false;
  if(loginControl || checkInMode===8){
    try{const w=readWallet();walletProof=!!w && w.balance>0;}catch(_){}
  }
  const signed=!!confirmed || walletProof || data.claimed===true;
  if(shortGate || (loginControl && !signed && !dailyControl))return 'auth';
  // Read-only preflight. Do not open a task or touch the claim button here.
  if(checkInMode===8)return signed?'connected':dailyControl?'ready':'wait';
  if(!/^\/p\/coin-index\//.test(location.pathname) && !accountOnly)return 'wait';
  const offerToday=gateText.match(/check[ -]?in today for\s*:?\s*(\d{1,5})\s*coins?/i);
  const tomorrowOnly=/get\s+\d+\s+check[ -]?in coins tomorrow/i.test(gateText) && /earn more coins/i.test(gateText);
  const retry=checkInMode===5;
  const prior=retry?skippedRewards:null;
  const live=retry?readWallet():null;
  const gain=live && prior.before>=0 && prior.amount>0 && live.balance-prior.before===prior.amount;
  const isConfirmed=(!offerToday && (data.claimed===true || visible(confirmed) || tomorrowOnly)) || gain;
  // Read-only cross-check for a locally confirmed round, before opening any bonus UI.
  const verifyDaily=checkInMode===7;
  if(verifyDaily && !offerToday)return isConfirmed?'daily-confirmed':'wait';
  const excluded=/(?:items?\s+at\s+)?(?:US\s*)?\$\s*0[.,]10?\b|prize\s*land|\b(?:water|watering)\b|השקיה/i;
  const nextTitle=/^(Explore sponsored items|Browse surprise items|Browse recently viewed items|View (?:your )?["“]?Coins Savings Recap["”]?|View Super discounts|Search for what you love|Coupons (?:&|and) shopping credits for you!?)(?=\s|\+|$)/i;
  const openRewards=()=>{
    if(window.coinPocketOpenedRewards)return false;
    const control=Array.from(document.querySelectorAll('button,[role="button"],a,div,span')).find(el=>
      visible(el) && /^(Earn more coins|הרוויחו עוד מטבעות|קבלו עוד מטבעות)$/i.test(normalize(el.innerText || el.getAttribute('aria-label'))) &&
      !el.closest('[disabled],[aria-disabled="true"]') &&
      (el.matches('button,[role="button"],a') || typeof el.onclick==='function' || getComputedStyle(el).cursor==='pointer'));
    if(!control)return false;
    window.coinPocketOpenedRewards=true;
    control.click();
    return true;
  };
  // Only the action area can indicate completion. The calendar artwork also has a tick.
  const checkedAction=row=>{
    const box=row.getBoundingClientRect();
    const controls=row.querySelectorAll('button,[role="button"],a,span,div,i,img,svg,path,use,em');
    for(const el of controls){
      if(!visible(el))continue;
      const r=el.getBoundingClientRect(), style=getComputedStyle(el);
      if(!(r.left+r.width/2>box.left+box.width*.67 && r.width<box.width*.42 && r.height>0) ||
         r.top<box.top-2 || r.bottom>box.bottom+2 || style.opacity==='0')continue;
      const label=normalize(el.innerText || el.textContent);
      if(/^(?:go|claim|collect)$/i.test(label))continue;
      const attrs=['aria-label','alt','title','data-status','data-state','class','src','href']
        .map(key=>el.getAttribute(key)||'').join(' ')+' '+(style.backgroundImage||'');
      if(/^(?:[✓✔✅☑]️?|done|completed|claimed|נאסף|הושלם)$/i.test(label) ||
         /(?:^|[ _./#-])(?:claimed|checked|done|completed|success|checkmark|tick)(?:$|[ _./?#-])/i.test(attrs))return true;
      // An unlabelled icon on the mint action pill used by the mobile layout.
      const icon=el.querySelector?.('svg,img,i,[class*="icon" i]');
      if(!label && r.width>=box.width*.14 && r.width>r.height*1.3 &&
         (icon || style.backgroundImage && style.backgroundImage!=='none')){
        const mark=icon && getComputedStyle(icon);
        const paints=[style.color,style.fill,style.stroke,mark&&mark.fill,mark&&mark.stroke,mark&&mark.color];
        const green=paints.some(v=>{
          const m=(v||'').match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)/);
          return m && +m[2]>+m[1]+24 && +m[2]>=+m[3] && +m[2]>100;
        });
        if(green && (icon || el.closest('[disabled],[aria-disabled="true"]')))return true;
      }
      const rgb=(style.backgroundColor||'').match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([.\d]+))?\)/);
      if((!label || /^[✓✔]$/.test(label)) && rgb && Number(rgb[4]||1)>0 && +rgb[2]>+rgb[1]+6 && +rgb[3]>+rgb[1]+4 &&
         +rgb[2]>=+rgb[3] && r.width>=box.width*.14 && r.width>r.height*1.3 &&
         (icon || el.closest('[aria-disabled="true"],[disabled]') || (style.backgroundImage && style.backgroundImage!=='none')))return true;
    }
    return false;
  };
  const inventory=checkInMode===6;
  if(inventory || checkInMode===3 || checkInMode===4){
    const wallet=readWallet();
    const balance=wallet && Number.isInteger(wallet.balance)?wallet.balance:-1;
    if(checkInMode===4)return 'sponsored:balance:'+balance;
    if(!inventory && balance<0)return 'sponsored:no-balance';
    const textOf=el=>normalize(el.innerText || el.getAttribute('aria-label'));
    const targetSelector='button,[role="button"],a,[class*="button" i],[class*="reward" i],div,span';
    const candidates=Array.from(document.querySelectorAll(targetSelector));
    let rowFound=false, panel=null, surprise=null;
    const offers=new Map();
    const remember=({key,amount})=>{
      const m=key.match(/^(.+)@(\d+)\/(\d+)$/);
      if(!m || +m[3]>99 || +m[2]>=+m[3])return;
      for(let i=+m[2];i<+m[3];i++){
        const id=m[1]+'@'+i+'/'+m[3];
        if(!(skippedRewards||[]).includes(id))offers.set(id,+amount);
      }
    };
    const press=({target,key,title,amount})=>{
      if(target.scrollIntoView)target.scrollIntoView({block:'center'});
      target.click();
      return 'sponsored:pressed:'+balance+':'+amount+':'+key+':'+title;
    };
    const observeRow=row=>{
      rowFound=true;
      for(let parent=row.parentElement;parent && parent!==document.body;parent=parent.parentElement){
        if(parent.scrollHeight>parent.clientHeight+4 && /auto|scroll/.test(getComputedStyle(parent).overflowY)){
          panel=parent;break;
        }
      }
    };
    const isSurprise=title=>/browse surpri?se items|tap 3 items on this page/i.test(title);
    for(const target of candidates){
      if(!visible(target) || target.closest('header,nav,footer,[disabled],[aria-disabled="true"]'))continue;
      if(/disabled|claimed|completed/i.test(String(target.className)) || getComputedStyle(target).pointerEvents==='none')continue;
      if(!(target.matches('button,[role="button"],a,[class*="button" i],[class*="reward" i]') ||
           typeof target.onclick==='function' || getComputedStyle(target).cursor==='pointer'))continue;
      const offer=textOf(target).match(/^\+\s*([1-9]\d{0,3})(?:\s*(\d{1,2}\s*\/\s*\d{1,2}))?$/);
      if(!offer)continue;
      if(target.matches('a') && target.href && !/^https:\/\/([^/.]+\.)*aliexpress\.com(?=[:/]|$)/i.test(target.href))continue;
      for(let row=target.parentElement,depth=0;row && row!==document.body && depth<5;row=row.parentElement,depth++){
        const parts=normalize(row.innerText).match(/^(.{3,100}?)\s*(?:(\d{1,2}\s*\/\s*\d{1,2})\s*)?\+\s*([1-9]\d{0,3})(?:\s*(\d{1,2}\s*\/\s*\d{1,2}))?(?:\s*([✓✔✅]))?$/);
        if(!parts || parts[3]!==offer[1])continue;
        const title=parts[1].trim();
        if(excluded.test(title)){observeRow(row);break;}
        if( (row.parentElement && normalize(row.parentElement.innerText).length<260 &&
           excluded.test(normalize(row.parentElement.innerText))))break;
        // A reward caption nested in a modern GO card is not itself a second task.
        if(nextTitle.test(title) && row.parentElement && /\bGO\b/i.test(normalize(row.parentElement.innerText)))continue;
        const progress=parts[2] || parts[4] || offer[2];
        if(!/\p{L}/u.test(title) || /\+\s*\d|\d+\s*\/\s*\d|daily check[-‑– ]in/i.test(title))continue;
        observeRow(row);
        const counts=progress?progress.split('/').map(Number):[0,1];
        const key=encodeURIComponent(title.toLowerCase())+'@'+counts.join('/');
        if((skippedRewards||[]).includes(key) || counts[0]>=counts[1] || parts[5] || /buy|purchase|checkout|payment|subscribe|הזמן|רכיש|תשלום|קנה/i.test(title))break;
        const job={target,key,title,amount:offer[1]};
        if(inventory){remember(job);break;}
        if(isSurprise(title)){surprise=job;break;}
        return press(job);
      }
    }
    // New layout separates the reward label from the GO control and progress badge.
    for(const target of candidates){
      if(!visible(target) || !/^(?:\d+\s*\/\s*\d+\s*)?GO(?:\s*\d+\s*\/\s*\d+)?$/i.test(textOf(target)))continue;
      if(target.closest('header,nav,footer,[disabled],[inert],[aria-disabled="true"],[data-disabled="true"]') ||
         /disabled|claimed|completed/i.test(String(target.className)) || getComputedStyle(target).pointerEvents==='none')continue;
      const link=target.closest('a[href]');
      if(link && !/^https:\/\/([^.\/]+\.)*aliexpress\.com\//i.test(link.href))continue;
      for(let row=target.parentElement,depth=0;row && row!==document.body && depth<7;row=row.parentElement,depth++){
        const text=normalize(row.innerText);
        if(excluded.test(text)){if(text.length<=300)observeRow(row);break;}
        if(text.length>300 || /daily check[-‑– ]in|buy now|purchase|checkout|payment|subscribe/i.test(text))break;
        const name=text.match(nextTitle), rewards=text.match(/\+\s*[1-9]\d{0,3}/g)||[];
        if(!name || !rewards.length)continue;
        if(rewards.length!==1 || (text.match(/\bGO\b/gi)||[]).length!==1)break;
        observeRow(row);
        const progress=text.match(/(\d+)\s*\/\s*(\d+)/);
        const counts=progress?[+progress[1],+progress[2]]:[0,1];
        const key=encodeURIComponent(name[1].toLowerCase())+'@'+counts.join('/');
        if(counts[0]>=counts[1] || (skippedRewards||[]).includes(key))break;
        const job={target,key,title:name[1],amount:rewards[0].replace(/\D/g,'')};
        if(inventory){remember(job);break;}
        if(isSurprise(text)){surprise=job;break;}
        return press(job);
      }
    }
    if(inventory){
      // The +1 action belongs to the bonus list, separate from the main daily reward.
      for(const el of document.querySelectorAll('span,div,p,strong,h2,h3,h4')){
        if(!visible(el) || !/^(?:daily check[-‑– ]in|צ['׳’]?ק[ -]?אין יומי|כניסה יומית)$/i.test(textOf(el)))continue;
        for(let row=el.parentElement;row && row!==document.body;row=row.parentElement){
          const t=normalize(row.innerText);
          if(t.length>280 || /explore sponsored|browse surprise|view super discounts|earn more coins/i.test(t))break;
          const rewards=t.match(/\+\s*\d{1,4}/g)||[];
          if(rewards.length!==1)continue;
          observeRow(row);
          if(checkedAction(row))break;
          const action=Array.from(row.querySelectorAll(targetSelector)).some(b=>
            visible(b) && !b.closest('[disabled],[aria-disabled=true],[inert],[data-disabled=true]') &&
            !/disabled|claimed|completed/i.test(String(b.className)) && getComputedStyle(b).pointerEvents!=='none' &&
            (/^(go|collect|claim|התחל|קדימה|אסוף)$/i.test(textOf(b)) || (/^\+\s*\d+$/.test(textOf(b)) &&
             b.matches('button,[role="button"],a'))));
          if(action){remember({key:'daily@0/1',amount:rewards[0].replace(/\D/g,'')});break;}
        }
      }
      if(!rowFound && !/daily check[-‑– ]in|explore sponsored items|browse surprise items/i.test(gateText)){
        return openRewards()?'sponsored:opening':'sponsored:waiting';
      }
      if(!rowFound)return 'sponsored:waiting';
      const out={offers:{},height:panel?panel.scrollHeight:0,more:false};
      offers.forEach((value,key)=>{out.offers[key]=value;});
      if(panel && panel.scrollTop+panel.clientHeight<panel.scrollHeight-3){
        const before=panel.scrollTop;
        panel.scrollTop+=Math.max(1,Math.floor(panel.clientHeight*.75));
        out.more=panel.scrollTop>before;
      }
      // Rewind only when the caller has observed a stable bottom.
      if(panel && (skippedRewards||[]).includes('#rewind'))panel.scrollTop=0;
      return out;
    }
    // Give lazy-loaded rows below the fold a chance before running the three-item task.
    if(panel && panel.scrollTop+panel.clientHeight<panel.scrollHeight-3){
      const before=panel.scrollTop;
      panel.scrollTop+=Math.max(1,Math.floor(panel.clientHeight*.75));
      if(panel.scrollTop>before){
        window.coinLastScan=null;
        return 'sponsored:scroll';
      }
    }
    if(surprise){
      const signature=surprise.key+'|'+(panel?panel.scrollHeight:0)+'|'+(skippedRewards||[]).length;
      if(window.coinLastScan?.signature!==signature)window.coinLastScan={signature,since:Date.now()};
      if(Date.now()-window.coinLastScan.since<4000)return 'sponsored:deferred';
      return press(surprise);
    }
    if(!rowFound && !/daily check[-‑– ]in|explore sponsored items|browse surprise items/i.test(gateText) && openRewards())return 'sponsored:opening';
    if(rowFound)return 'sponsored:unavailable';
    return 'sponsored:waiting';
  }

  if(checkInMode && !retry && !verifyDaily){
    const taskName=/^(?:Daily check[-‑– ]in|צ['׳’]?ק[ -]?אין יומי|כניסה יומית)$/i;
    const reward=/^\+\s*[1-9]\d{0,3}(?:\s*(?:coins?|מטבעות))?$/i;
    const completed=/^(?:claimed|completed|checked in|done|נאסף|הושלם|בוצע|[✓✔✅])$/i;
    const labels=Array.from(document.querySelectorAll('span,div,p,strong,h2,h3,h4')).filter(el=>
      visible(el) && taskName.test(normalize(el.innerText)) &&
      !Array.from(el.children).some(child=>taskName.test(normalize(child.innerText))));
    let result=labels.length?'check-in:no-control':'check-in:no-row';
    for(const label of labels){
      for(let row=label.parentElement, depth=0;row && row!==document.body && depth<9;row=row.parentElement,depth++){
        const rowText=normalize(row.innerText);
        if(!rowText.startsWith(normalize(label.innerText)))continue;
        const remainder=rowText.slice(normalize(label.innerText).length).trim();
        if(completed.test(remainder))return 'check-in:completed';
        if(rowText.length>320 || /explore sponsored|recently viewed|browse surprise|coins savings recap|view super discounts|tap \d+ items/i.test(remainder))break;
        const rewards=remainder.match(/\+\s*[1-9]\d{0,3}(?!\d)/g)||[];
        if(rewards.length!==1)continue;
        const amount=rewards[0];
        const legacy=reward.test(remainder);
        const candidates=Array.from(row.querySelectorAll('button,[role="button"],a,[class*="button" i],[class*="reward" i],span,div'));
        const disabled=el=>Boolean(el.closest('[disabled],[aria-disabled="true"],[inert],[data-disabled="true"]')) ||
          /disabled|claimed|completed/i.test(String(el.className)) ||
          ['none','not-allowed'].includes(getComputedStyle(el).pointerEvents) || getComputedStyle(el).cursor==='not-allowed';
        const target=candidates.find(el=>visible(el) && (legacy?reward:/^(?:go|claim|collect|התחל|קדימה|אסוף)$/i).test(normalize(el.innerText || el.getAttribute('aria-label'))) &&
          (!legacy || el.matches('button,[role="button"],a,[class*="button" i],[class*="reward" i]') ||
            typeof el.onclick==='function' || getComputedStyle(el).cursor==='pointer' || disabled(el)));
        if(legacy && target && !disabled(target) && !target.matches('button,[role="button"],a') && checkedAction(row))return 'check-in:checked';
        if(!target){
          if(checkedAction(row))return 'check-in:checked';
          continue;
        }
        if(disabled(target)){if(checkedAction(row))return 'check-in:checked';result='check-in:disabled';break;}
        if(checkInMode===2){result='check-in:available';break;}
        if(target.scrollIntoView)target.scrollIntoView({block:'center'});
        const wallet=readWallet();
        const before=wallet && Number.isInteger(wallet.balance)?wallet.balance:-1;
        target.click();
        return 'check-in:pressed:'+amount.replace(/[^0-9]/g,'')+':'+before;
      }
    }
    if(checkInMode===1 && !labels.length && openRewards())return 'check-in:opening-rewards';
    if(!labels.length && /explore sponsored items|browse surprise items|coins savings recap|view super discounts|browse recently viewed items/i.test(gateText))result='check-in:other-tasks';
    if(checkInMode===2){
      const wallet=readWallet();
      if(wallet && Number.isInteger(wallet.balance))return result+":"+wallet.balance;
    }
    return result;
  }

  if (isConfirmed || (accountOnly && !verifyDaily) || (retry && (!prior.ready || (prior.before>=0 && (!live || live.balance!==prior.before)) || (prior.before<0 && !offerToday)))) {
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
    const amount=gain?prior.amount:today?number(today[1].replace(/\s/g,'')):checkedText?number(checkedText[1]):null;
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
  const labelOf=el=>normalize(el.innerText || el.textContent || el.getAttribute('aria-label'));
  const collectLabel=/^(?:collect(?: now)?|check[ -]?in|claim(?: now)?|אסוף(?: עכשיו)?|איסוף(?: יומי| מטבעות)?|לאסוף|לאיסוף|אספו)(?:\s*\+?\d+)?(?:\s*(?:coins?|מטבעות))?$/i;
  let target=Array.from(document.querySelectorAll(dedicated)).find(el=>visible(el) && !/earn more|tomorrow/i.test(labelOf(el)));
  if(target && /earn more|tomorrow/i.test(labelOf(target)))target=null;
  if(!target && daily)target=[daily,...daily.querySelectorAll('button,[role="button"]')].find(el=>visible(el)&&collectLabel.test(labelOf(el)));
  if(!target && (offerToday || daily)){
    target=Array.from(document.querySelectorAll('button,[role="button"],div,span,a')).find(el=>{
      if(!visible(el) || !collectLabel.test(labelOf(el)))return false;
      for(let n=el.parentElement;n && n!==document.body;n=n.parentElement){
        const text=normalize(n.innerText);
        if(text.length>600 || /sponsored items|daily check-in/i.test(text))break;
        if(n===daily || (offerToday && text.includes(offerToday[0])))return true;
      }
      return false;
    });
  }
  let reason='לא נמצא כפתור איסוף';
  function usable(el){
    reason='הכפתור מושבת';
    if(!visible(el) || el.disabled || el.closest('[disabled],[aria-disabled="true"],[inert],[data-disabled="true"]'))return false;
    for(let n=el;n && n!==document.body;n=n.parentElement){
      const style=getComputedStyle(n);
      reason='הכפתור עדיין חסום';
      if((n===el && /disabled|loading|inactive/i.test(String(n.className))) || (n===el && style.pointerEvents==='none') ||
         style.cursor==='not-allowed' || Number(style.opacity)<0.55)return false;
      const rgb=(style.backgroundColor||'').match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)/);
      if(rgb && (n===el || n.matches('button,[role="button"],#signButton')) && style.backgroundImage==='none' &&
         +rgb[1]>=120 && +rgb[1]<250 && Math.abs(rgb[1]-rgb[2])<10 && Math.abs(rgb[2]-rgb[3])<10){reason='הכפתור אפור';return false;}
      if(n===daily)break;
    }
    return true;
  }
  if(verifyDaily)return target && usable(target)?'daily-available':'wait';
  if(target && usable(target) && (!window.coinPocketPressed || retry)){
    const label=(labelOf(target)||'כפתור האיסוף היומי').slice(0,80);
    const amount=offerToday || label.match(/\+(\d{1,7})/);
    if(amount)window.coinPocketExpectedReward=Number(amount[1]);
    const wallet=live || readWallet();
    const known=wallet && Number.isInteger(wallet.balance);
    if(!known){
      if(!window.coinMissingSince)window.coinMissingSince=Date.now();
      if(!offerToday || Date.now()-window.coinMissingSince<8000)
        return {state:'waiting',daily:true,reason:'נמצא כפתור פעיל · ממתין ליתרה'};
    }
    if(retry && !offerToday && !daily)return {state:'waiting',daily:true};
    if(target.scrollIntoView)target.scrollIntoView({block:'center',behavior:'instant'});
    target.click();
    window.coinPocketPressed=true;
    return {state:'pressed',label,baseline:known?wallet.balance:-1,baselineWorth:known?wallet.worth:null,expected:window.coinPocketExpectedReward};
  }
  return {state:'waiting',daily:!!daily || !!offerToday || !!target,blocked:!!target,reason};
})();
