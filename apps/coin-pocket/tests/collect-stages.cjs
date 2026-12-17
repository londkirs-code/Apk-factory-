const assert = require('node:assert/strict');
const {readFileSync} = require('node:fs');
const vm = require('node:vm');
const code = readFileSync(__dirname+'/../app/src/main/assets/collect.js','utf8');
const collector = readFileSync(__dirname+'/../app/src/main/java/il/co/londkirs/coinpocket/Collector.java','utf8');
const assertTiming = pattern => assert.match(collector, pattern);
assertTiming(/allowTime\(probe\?330000:540000\)/);
assertTiming(/firstConfirmedBalance=result[\s\S]*?allowTime\(300000\)/);
const button = (label) => ({
  textContent:label, innerText:label, clicks:0, children:[],closest(){return null},matches(){return false},
  getBoundingClientRect(){return {width:20}}, getAttribute(){return null},
  querySelectorAll(){return this.children}, click(){this.clicks++}
});
const daily=button('Daily coins'), sponsored=button('Collect now +1'), claim=button('Collect now +50');
let checked=false, balance=107, worth='₪3.56';
const context = {
  location:new URL('https://m.aliexpress.com/p/coin-index/index.html'),
  getComputedStyle:()=>({visibility:'visible'}), window:{}, checkInMode:0, accountOnly:false,
  readWallet:()=>({balance,worth}),document:{
    body:{innerText:'Daily coins Today +50 Tomorrow 60 Day 7 70'},
    querySelector:()=>null,
    querySelectorAll(selector){
      if(selector.includes('aecoin-today-unchecked'))return [daily];
      if(selector.includes('aecoin-today-checked') && checked)return [daily];
      if(selector==='button,[role="button"]')return [sponsored];
      return [];
    }
  }
};
const poll = () => vm.runInNewContext(code,context);
assert.equal(poll().state,'waiting');
daily.children=[claim];
const press=poll();
assert.equal(press.state,'pressed');assert.equal(press.baseline,107);
assert.equal(press.baselineWorth,'₪3.56');assert.equal(press.expected,50);
assert.equal(poll().state,'waiting');
context.accountOnly=true;
assert.equal(poll().state,'connected');
checked=true;
assert.equal(poll().state,'confirmed');assert.equal(poll().balance,107);
balance=157;worth='₪5.22';
assert.equal(poll().balance,157);assert.equal(poll().worth,'₪5.22');
assert.equal(claim.clicks,1);assert.equal(sponsored.clicks,0);
console.log('PASS: delayed daily control, single click, separate confirmation, delayed wallet');

// Guest landing page uses the coins URL with no password input or redirect.
context.document.body.innerText='AliExpress\nLog in';
for(const mode of [true,false]){
  context.accountOnly=mode;
  assert.equal(poll(),'auth');
}
checked=false;
context.document.body.innerText='Welcome back to AliExpress';
const login=button('Log in');
let header=false;
login.closest=()=>header?{}:null;
context.document.querySelectorAll=selector=>selector.includes('input[type="submit"]')?[login]:[];
assert.equal(poll(),'auth');
header=true;
context.accountOnly=false;
assert.equal(poll().state,'waiting');
console.log('PASS: guest gate, manual and automated checks, optional navigation login');

const walletCode=readFileSync(__dirname+'/../app/src/main/assets/wallet.js','utf8');
context.readWallet=()=>vm.runInNewContext(walletCode,context);
context.window={};
const collect=button('Collect');
const page=context.document.body;
context.document.querySelectorAll=selector=>selector.startsWith('#signButton')?[collect]:[];
let grey=true;
context.getComputedStyle=()=>({visibility:'visible',backgroundColor:grey?'rgb(238, 238, 238)':'rgb(250, 119, 15)',backgroundImage:'none',opacity:'1'});
const offer='11 day streak\nCheck in today for: 50 coins\nToday 50\nWorth ₪1.70\nCollect';
page.innerText='581 ≈ ₪19.80\npoke...\n'+offer;
assert.equal(poll().state,'waiting');
assert.equal(collect.clicks,0);
assert.equal(context.readWallet().worth,'₪19.80');
grey=false;
page.innerText='Coins\n581 ≈ US $5.81\n'+offer;
const first=poll();
assert.equal(first.baseline,581);
assert.equal(first.expected,50);
assert.equal(first.baselineWorth,null);
context.checkInMode=5;
context.skippedRewards={ready:false,before:581,amount:50};
assert.equal(poll().state,'connected');
assert.equal(collect.clicks,1);
context.skippedRewards.ready=true;
grey=true;
assert.equal(poll().state,'waiting');
grey=false;
assert.equal(poll().state,'pressed');
page.innerText='Coins 631 ≈ ₪21.50\n'+offer;
assert.equal(poll().state,'confirmed');
assert.equal(poll().balance,631);
assert.equal(collect.clicks,2);
page.innerText=offer;
assert.equal(context.readWallet(),null);
console.log('PASS: gray to orange, US and ILS, missed click, retry, credit, no reward as wallet');

const inspect=readFileSync(__dirname+'/../app/src/main/assets/inspect-page.js','utf8');
const inspectPage=()=>vm.runInNewContext(inspect,context);
context.document.querySelectorAll=()=>[];
for(const value of ['', '  \u200b\n', 'Loading…','...']){
  page.innerText=value;
  assert.equal(inspectPage().blank,true);
}
context.document.querySelector=()=>({});
assert.equal(inspectPage().privatePage,true);
context.document.querySelector=()=>null;
page.innerText='Header\n581 ≈ US $5.81\n'+offer;
assert.equal(context.readWallet().balance,581);
assert.equal(inspectPage().blank,false);
assert.match(inspectPage().lines,/581/);
context.checkInMode=0;
context.window={};
context.document.querySelectorAll=selector=>selector.startsWith('#signButton')?[collect]:[];
page.innerText=offer;
assert.match(poll().reason,/ממתין ליתרה/);
context.window.coinMissingSince-=9000;
assert.equal(poll().baseline,-1);
context.checkInMode=5;
context.skippedRewards={before:-1,amount:50,ready:false};
page.innerText='Coins 581 ≈ US $5.81\n'+offer;
assert.equal(poll().state,'connected');
page.innerText='Coins 631 ≈ US $6.31\nGet 50 check-in coins tomorrow!\nEarn more coins';
assert.equal(poll().state,'confirmed');
console.log('PASS: blank screens, protected pages, live text, absent baseline, site confirmation');

const roll=Array.from({length:10},(_,i)=>i).join('\n');
const headerText=worth=>'Coins\n'+[roll,roll,roll].join('\n')+'\n≈ '+worth+'\n12 day streak\nDaily check-in\nGO';
context.window={};
context.document.querySelectorAll=()=>[];
page.innerText=headerText('₪21.51');
assert.equal(context.readWallet(),null);
assert.match(inspectPage().lines,/Daily check-in/);
assert.doesNotMatch(inspectPage().lines,/0 · 1 · 2/);
context.window.coinMetrics={balance:631};
assert.equal(context.readWallet().balance,631);
assert.equal(context.readWallet().worth,'₪21.51');
context.window={};
page.innerText=headerText('US $6.31');
assert.equal(context.readWallet().balance,631);
page.innerText=headerText('₪21.51');
assert.equal(context.readWallet().balance,631);
assert.equal(context.readWallet().worth,'₪21.51');
context.window={innerHeight:800};
const glyphs=[6,3,1].flatMap((digit,column)=>{
  const clip={textContent:'0123456789',getBoundingClientRect:()=>({top:80,height:20}),parentElement:page};
  return Array.from({length:10},(_,i)=>({textContent:String(i),parentElement:clip,
    getBoundingClientRect:()=>({left:column*10,width:10,height:20,top:80+(i-digit)*20})}));
});
context.getComputedStyle=()=>({overflowY:'hidden',visibility:'visible'});
context.document.querySelectorAll=()=>glyphs;
assert.equal(context.readWallet().balance,631);
console.log('PASS: rolling digits ignored, API, dollar conversion, local worth, clipped columns');
const task=button('Daily check-in'),go=button('GO');
const card=button("Daily check-in Finish today's check-in + 1 GO");
card.children=[task,go];task.parentElement=card;card.parentElement=page;
context.document.querySelectorAll=s=>s.startsWith('span,div,p,')?[task]:[];
context.checkInMode=1;
context.window.coinMetrics={balance:631};
assert.equal(poll(),'check-in:pressed:1:631');
context.checkInMode=2;
context.window.coinMetrics.balance=632;
assert.equal(poll(),'check-in:available:632');
assert.equal(go.clicks,1);
card.innerText+=' Explore sponsored items +5 GO';
context.checkInMode=1;
assert.equal(poll(),'check-in:no-control');
assert.equal(go.clicks,1);
console.log('PASS: scoped GO in inline daily bonus, post-click wallet, no adjacent task');
page.innerText=roll.repeat(3);
assert.equal(inspectPage().blank,true);
page.innerText=headerText('₪21.51');
assert.equal(inspectPage().blank,false);
console.log('PASS: rolling placeholders do not start bonus timer');

// Reproduce the actual three-slide header, including the transient +1 animation.
context.window={};
context.document.querySelectorAll=()=>[];
const combined='(function(){const read='+inspect+'if(!read.privatePage){try{read.wallet='+walletCode+'}catch(e){read.walletError=true;}}return read;})()';
const sample=()=>vm.runInNewContext(combined,context);
const carousel=(ils,usd)=>[roll,roll,roll,'≈ ₪'+ils,'≈ US $'+usd,'≈ ₪'+ils,'12','day streak','Get 50 check-in coins tomorrow!','Worth ₪1.70','Earn more coins','Free shipping over ₪42.00','$51.39'].join('\n');
page.innerText=carousel('21.51','6.31');
assert.equal(sample().wallet.balance,631);
assert.equal(sample().wallet.worth,'₪21.51');
context.checkInMode=1;
card.innerText="Daily check-in Finish today's check-in +1 GO";
context.document.querySelectorAll=s=>s.startsWith('span,div,p,')?[task]:[];
assert.equal(poll(),'check-in:pressed:1:631');
page.innerText='+1\n'+carousel('21.54','6.32');
const latest=sample();
assert.equal(latest.wallet.balance,632);
assert.equal(latest.wallet.worth,'₪21.54');
context.checkInMode=2;
assert.equal(poll(),'check-in:available:632');
page.innerText=roll+'\n12 day streak\nWorth ₪1.70\n≈ US $51.39';
context.window={};
assert.equal(sample().wallet,null);
console.log('PASS: simultaneous ILS/USD/ILS, live +1 from 631 to 632, ignores products');

context.location=new URL('https://www.aliexpress.com/p/coin-pc-index/index.html');
page.innerText=carousel('21.54','6.32');
assert.equal(sample().wallet.balance,632);
context.document.querySelector=()=>({});
assert.equal(sample().privatePage,true);
assert.equal(sample().wallet,undefined);
context.document.querySelector=()=>null;
context.location=new URL('https://www.aliexpress.com/p/account/');
assert.equal(sample().wallet,undefined);
console.log('PASS: desktop wallet, no wallet or preview on protected pages');

context.location=new URL('https://m.aliexpress.com/p/coin-index/index.html');
context.window={coinMetrics:{balance:632}};
context.checkInMode=1;
context.skippedRewards=[];
const place=(el,left,width)=>Object.assign(el,{getBoundingClientRect:()=>({left,width,top:10,bottom:40,height:30})});
place(card,0,360);
const calendar=place(button('✓'),20,40);
const done=place(button(''),280,70);
done.getAttribute=k=>k==='class'?'icon-checked':null;
context.getComputedStyle=el=>({visibility:'visible',backgroundColor:el.tint});
context.document.querySelectorAll=s=>s.startsWith('span,div,p,')?[task]:[];
card.innerText="Daily check-in Finish today's check-in +1";
card.children=[calendar,task,done];
assert.equal(poll(),'check-in:checked');
done.getAttribute=()=>null;
assert.equal(poll(),'check-in:no-control');
done.tint='rgb(235, 249, 245)';
done.querySelector=()=>({});
assert.equal(poll(),'check-in:checked');
context.checkInMode=6;
assert.equal(Object.keys(poll().offers).length,0);
card.children=[calendar,task,go];
const beforeCount=go.clicks;
assert.equal(poll().offers['daily@0/1'],1);
assert.equal(go.clicks,beforeCount);
context.checkInMode=1;
assert.equal(poll(),'check-in:pressed:1:632');
context.checkInMode=3;
const offers=['Explore sponsored items','Browse surprise items','View "Coins Savings Recap"','View Super discounts','Browse recently viewed items',
 'Search for what you love','Coupons & shopping credits for you!', 'Items at $0.1 to get',
 'View your "Coins Savings Recap"'];
const controls=offers.map(title=>{
  const target=button('GO');
  target.parentElement=button(title+(title.startsWith('Items at')?' Add water x1 on Prize Land':' Browse this page for 15s')+' +5 0/2 GO');
  target.parentElement.parentElement=page;
  return target;
});
context.document.querySelectorAll=s=>s.endsWith('div,span')?controls:[];
let now=1000;
context.Date={now:()=>now};
context.checkInMode=6;
assert.equal(Object.keys(poll().offers).length,16);
const savedTitle=controls[0].parentElement.innerText;
controls[0].parentElement.innerText='Explore sponsored items +5 1/2 GO';
controls.push(controls[0]);
assert.equal(Object.values(poll().offers).reduce((n,v)=>n+v,0),75);
assert.ok(controls.every(c=>!c.clicks));
controls.pop();
controls[0].parentElement.innerText=savedTitle;
context.checkInMode=3;
for(const i of [0,2,3,4,5,6,8,1]){
  if(i===1){
    assert.equal(poll(),'sponsored:deferred');
    assert.equal(controls[1].clicks,0);
    now+=4500;
  }
  const res=poll().split(':');
  assert.deepEqual(res.slice(0,4),['sponsored','pressed','632','5']);
  assert.equal(res[5],offers[i]);
  context.skippedRewards.push(res[4]);
}
assert.equal(poll(),'sponsored:unavailable');
assert.deepEqual(controls.map(c=>c.clicks),offers.map((_,i)=>i===7?0:1));
context.skippedRewards=[];
controls[0].parentElement.innerText='Explore sponsored items +5 2/2 GO';
assert.equal(poll().split(':')[5],offers[2]);
console.log('PASS: right checkmark, mint icon, calendar excluded, GO queue advances and skips finished rounds');
const panel={scrollTop:0,clientHeight:100,scrollHeight:160,parentElement:page};
controls[1].parentElement.parentElement=panel;
context.getComputedStyle=el=>({overflowY:el===panel?'auto':'visible',visibility:'visible'});
let shown=[controls[1]];
context.document.querySelectorAll=s=>s.endsWith('div,span')?shown:[];
context.checkInMode=6;
assert.equal(poll().more,true);
context.skippedRewards=['#rewind'];
assert.equal(poll().more,false);
assert.equal(panel.scrollTop,0);
context.skippedRewards=[];
context.checkInMode=3;
assert.equal(poll(),'sponsored:scroll');
shown.push(controls[6]);
assert.equal(poll().split(':')[5],offers[6]);
controls[7].parentElement.innerText='Items at $0.1 to get Buy now +5 GO';
shown=[controls[7]];
assert.doesNotMatch(poll(),/pressed/);
assert.ok(collector.indexOf('if(sponsoredReturning && liveCount>=0')>0 &&
  collector.indexOf('if(sponsoredReturning && liveCount>=0')<collector.indexOf('if(now>=sponsoredDeadline)'));
console.log('PASS: lazy coupons before surprise, purchase excluded, verify late balance before timeout');
const actionSource=readFileSync(__dirname+'/../app/src/main/assets/bonus-action.js','utf8');
const action=kind=>vm.runInNewContext(actionSource.replace('$KIND',JSON.stringify(kind)),context);
context.location=new URL('https://m.aliexpress.com/prize-land');
const water=button('Water');
water.parentElement=button('Add water x1');
water.getClientRects=()=>[{}];
page.innerText='Prize Land';
context.document.querySelectorAll=()=>[water];
assert.equal(action('water'),'wait');
water.parentElement.innerText='Buy water $1';
assert.equal(action('water'),'wait');
assert.equal(water.clicks,0);
context.location=new URL('https://m.aliexpress.com/search');
class Field { set value(v){this.query=v;} }
const field=new Field();
Object.assign(field,button(''),{parentElement:{contains:el=>el===water},getClientRects:()=>[{}],dispatchEvent(){}});
water.innerText='Search';
context.HTMLInputElement=Field;
context.Event=class {};
context.document.querySelectorAll=s=>s.startsWith('input')?[field]:[water];
assert.equal(action('search'),'searched');
assert.equal(field.query,'phone case');
assert.equal(action('visit'),'ready');
console.log('PASS: task-specific keyword, timed visit and watering and $0.1 excluded');
