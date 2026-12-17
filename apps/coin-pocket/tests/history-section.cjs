const assert=require('node:assert/strict');
const vm=require('node:vm');
const fs=require('node:fs');
const script=fs.readFileSync(__dirname+'/../app/src/main/assets/history-section.js','utf8');
const doc={body:{innerText:'Coins'},defaultView:{getComputedStyle:()=>({visibility:'visible'})}};
function element(label){
  return {innerText:label,ownerDocument:doc,childElementCount:0,getClientRects:()=>[{}],
    contains(child){return child===this;},closest:()=>null,querySelector:()=>null,parentElement:{},scrollIntoView(){},click(){this.clicked=true;}};
}
const tabs=['All','Earned','Used','Expired'].map(element);
const balance=element('307'),arrow=element('>');balance.nextElementSibling=arrow;
let opened=false;
doc.querySelectorAll=sel=>sel.startsWith('[role="tab"]')?(opened?tabs:[]):sel.startsWith('.mycoin')?[balance]:[];
const select=vm.runInNewContext(script,{document:doc,window:{},location:{hostname:'m.aliexpress.com',pathname:'/p/coin-index/index.html'}});
assert.equal(select(0),'clicked');assert.equal(arrow.clicked,true);assert.equal(balance.clicked,undefined);
opened=true;
tabs.forEach((tab,index)=>{assert.equal(select(index),'selected');assert.equal(tab.clicked,true);});
console.log('PASS: balance arrow and all four site filters');
function visual(label,x,y,w,h){
 const el=element(label);el.tagName='SPAN';el.getAttribute=()=>null;
 el.getBoundingClientRect=()=>({left:x,top:y,right:x+w,bottom:y+h,height:h,width:w});return el;
}
const header=[visual('307',50,150,65,32),visual('>',122,152,15,24),visual('worth ₪10.38',15,193,128,20),visual('<',18,90,18,25),visual('>',342,370,15,20)];
doc.querySelectorAll=sel=>sel==='div,span,a,button,svg,img,i'?header:[];
const run=vm.runInNewContext(script,{document:doc,window:{},location:{hostname:'m.aliexpress.com',pathname:'/p/coin-index/index.html'}});
assert.equal(run(0),'clicked');assert.equal(header[1].clicked,true);assert.ok(header.every((n,i)=>i===1 || !n.clicked));
assert.equal(run(0),'waiting_recap');

// The amount rotates independently of tomorrow's reward. A background iframe is
// present before any click and must not prevent a retry on the unchanged page.
doc.defaultView.innerWidth=360;
doc.defaultView.innerHeight=360;
const pill=visual('632 ≈ US $6.32 ›',82,52,146,29);
const amount=visual('632 ≈ US $6.32',105,57,81,18);
const edge=visual('›',213,57,12,18);
const search=visual('poke...',236,52,79,29);
const tomorrow=visual('Worth ₪1.70',104,230,183,22);
const frame=element('');
frame.contentDocument=null;
pill.contains=child=>[amount,edge,pill].includes(child);
pill.querySelector=sel=>sel.includes('chevron')?edge:null;
let blocked=false, ready=false, clock=1000;
doc.elementFromPoint=x=>blocked?search:x>210?edge:amount;
doc.querySelectorAll=sel=>sel.startsWith('[role="tab"]')?(ready?tabs:[]):sel==='iframe'?[frame]:
  sel==='div,span,a,button,svg,img,i'?[amount,search,pill,edge,tomorrow]:[];
const modern=()=>vm.runInNewContext(script,{document:doc,window:{},Date:{now:()=>clock},
  location:{hostname:'m.aliexpress.com',pathname:'/p/coin-index/index.html'}});
const choose=modern();
assert.equal(choose(0),'pill');
assert.equal(pill.clicked,true);
assert.ok(!amount.clicked && !edge.clicked && !tomorrow.clicked && !search.clicked);
clock+=11999;
assert.equal(choose(0),'frame');
clock++;
pill.innerText='0123456789\n'.repeat(3)+'≈ ₪21.54\n≈ US $6.32\n≈ ₪21.54';
const [type,x,y]=choose(0).split(':');
assert.equal(type,'tap');
assert.equal(+x,155/360);
assert.equal(+y,66.5/360);
clock+=12000;
assert.equal(choose(0),'pill-arrow');
assert.equal(edge.clicked,true);
clock+=12000;
assert.equal(choose(0),'frame');
ready=true;
assert.equal(choose(1),'selected');
ready=false;
amount.innerText='632 ≈ ₪21.54';
pill.innerText='632 ≈ ₪21.54';
blocked=true;
assert.equal(modern()(0),'covered');
blocked=false;
assert.equal(modern()(0),'pill');
assert.ok(!search.clicked && !tomorrow.clicked);
console.log('PASS: full mobile balance, rotating USD/ILS, bounded center and edge retries, overlay and late tabs');
