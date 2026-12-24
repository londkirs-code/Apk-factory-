const assert=require('node:assert/strict');
const source=require('node:fs').readFileSync(require('node:path').join(__dirname,'../app/src/main/assets/surprise-items.js'),'utf8');
const run=new Function('document','location','$SEEN','$PREVIOUS','$WAITING','$RECOVER','$PLAN','return '+source);
const seen=[], taps=[];
const view={innerWidth:360,innerHeight:300,getComputedStyle:()=>({visibility:'visible'})};
let offset=0;
const doc={defaultView:view,querySelector:()=>null,querySelectorAll:s=>s==='iframe'?[]:[badge,meter],
  elementFromPoint:(x,y)=>y>=0 && y<300?cards.find((c,i)=>c.getBoundingClientRect().top+70===y && (i%2)*160+70===x):null};
function node(innerText,parentElement,top=0){
  return {innerText,parentElement,ownerDocument:doc,getClientRects:()=>[1],
    getBoundingClientRect:()=>({top:top-offset,bottom:top-offset+140,height:140,width:140,left:0})};
}
doc.body=node('Earn more coins Browse surprise items Tap 3 items on this page GO 0/2 View Super discounts 0/3');
const badge=node('0/3',doc.body),panel=node('Browse surprise items Tap 3 items on this page to earn 5 coins',doc.body);
const meter=node('+5 0 / 3',panel);
const cards=['a','b','a','c','d'].map((id,i)=>{
  const top=150+Math.floor(i/2)*190;
  const photo=node('',node('Product 12 sold ₪55',panel),top);
  const rect=photo.getBoundingClientRect;photo.getBoundingClientRect=()=>({...rect(),left:(i%2)*160});
  return Object.assign(photo,{src:'https://example.invalid/'+id+'.jpg?x='+i,
    closest:()=>null,querySelector:()=>null,contains:hit=>hit===photo,
    scrollIntoView(){offset=top-80;},click(){taps.push(id);}});
});
panel.querySelectorAll=()=>cards;
function step(previous=-1,waiting=false){
  const r=run(doc,new URL('https://m.aliexpress.com/'),seen,previous,waiting);
  if(r.state==='opened')seen.push(r.key);
  return r.state;
}
meter.innerText='0/2';assert.equal(step(),'menu');
meter.innerText='+50 / 3';assert.equal(step(),'opened');
assert.equal(step(0,true),'progress');
meter.innerText='1 / 3';assert.equal(step(0,true),'progress');assert.equal(step(1,false),'opened');
meter.innerText='2/3';assert.equal(step(1,true),'progress');assert.equal(step(2,false),'scrolling');
assert.equal(step(2,false),'opened');assert.deepEqual(taps,['a','b','c']);
meter.innerText='0/3';assert.equal(step(2,false),'progress');
meter.innerText='3/3';assert.equal(step(2,true),'complete');
seen.length=0;offset=0;meter.innerText='2/3';assert.equal(step(),'opened');
assert.equal(step(2,true),'progress');assert.equal(step(2,false),'opened');
assert.deepEqual(taps,['a','b','c','a','b']);
console.log('PASS: menu behind popup, distinct products, scroll, delayed meter, reset, partial round and retry');
// Resume a partially completed task when the grid uses CSS images without prices.
const inspect=(keys=[],fallback=true)=>run(doc,new URL('https://m.aliexpress.com/'),keys,1,false,fallback);
offset=0;meter.innerText='1 / 3';
for(const c of cards){
  c.parentElement.innerText='';
  c.getAttribute=()=>null;
  c.bg='url("'+c.src+'")';delete c.src;
}
view.getComputedStyle=el=>({visibility:'visible',backgroundImage:el.bg||'none'});
const normal=inspect([],false);
assert.equal(normal.state,'noCard');assert.equal(normal.stats.unknown,5);
const first=inspect();
assert.equal(first.state,'touch');assert.equal(first.x,70/360);assert.equal(first.y,220/300);
const second=inspect([first.key]);
assert.equal(second.state,'touch');assert.notEqual(first.key,second.key);
assert.equal(inspect([first.key,second.key]).state,'scrolling');
const third=inspect([first.key,second.key]);
assert.equal(third.state,'touch');assert.equal(third.key,'img:/c.jpg');
assert.equal(taps.length,5);
offset=0;panel.querySelectorAll=()=>cards.slice(0,1);
assert.equal(inspect().state,'noCard');
panel.querySelectorAll=()=>cards;
cards[0].closest=s=>s.includes('button')?{}:null;
assert.equal(inspect().stats.unsafe,1);
doc.querySelector=()=>({});
assert.equal(inspect().state,'protected');
console.log('PASS: partial round, CSS grid, viewport touch targets, no double dispatch, isolated image and protected controls excluded');
doc.querySelector=()=>null;
cards[0].closest=()=>null;
const url=new URL('https://m.aliexpress.com/');
const prepare=run(doc,url,[],1,false,true,'');
assert.equal(prepare.state,'plan');
assert.equal(run(doc,url,[],1,false,true,prepare.key).state,'touch');
const original=doc.elementFromPoint;
doc.elementFromPoint=(x,y)=>x===35 && y===199?cards[0]:null;
assert.equal(inspect().x,35/360);
const overlay={closest:()=>null,contains:el=>el===cards[0],getBoundingClientRect:()=>({width:140})};
cards[0].parentElement.contains=()=>false;
doc.elementFromPoint=()=>overlay;
assert.equal(inspect().state,'touch');
doc.elementFromPoint=()=>null;
cards.forEach(c=>c.scrollIntoView=()=>{});
delete doc.__coinScroll;
for(let i=0;i<3;i++)assert.equal(inspect().state,'scrolling');
const stalled=inspect();
assert.equal(stalled.state,'stuck');
assert.ok(stalled.stats.empty>0 && stalled.stats.offscreen>0);
assert.equal(stalled.stats.changed,false);
doc.elementFromPoint=original;
console.log('PASS: revalidate target, alternative point, wrapper, blocked viewport and bounded scroll recovery');
