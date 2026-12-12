const assert=require('node:assert/strict');
const source=require('node:fs').readFileSync(require('node:path').join(__dirname,'../app/src/main/assets/surprise-items.js'),'utf8');
const run=new Function('document','location','$SEEN','$PREVIOUS','$WAITING','return '+source);
const seen=[], taps=[];
const view={innerWidth:360,getComputedStyle:()=>({visibility:'visible'})};
let offset=0;
const doc={defaultView:view,querySelectorAll:s=>s==='iframe'?[]:[badge,meter],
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
meter.innerText='1 / 3';assert.equal(step(0,true),'opened');
meter.innerText='2/3';assert.equal(step(1,true),'scrolling');
assert.equal(step(2,false),'opened');assert.deepEqual(taps,['a','b','c']);
meter.innerText='0/3';assert.equal(step(2,false),'progress');
meter.innerText='3/3';assert.equal(step(2,true),'complete');
seen.length=0;offset=0;meter.innerText='2/3';assert.equal(step(),'opened');
assert.equal(step(2,true),'progress');assert.equal(step(2,false),'opened');
assert.deepEqual(taps,['a','b','c','a','b']);
console.log('PASS: menu behind popup, distinct products, scroll, delayed meter, reset, partial round and retry');
