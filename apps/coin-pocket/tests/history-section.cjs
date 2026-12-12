const assert=require('node:assert/strict');
const vm=require('node:vm');
const fs=require('node:fs');
const script=fs.readFileSync(__dirname+'/../app/src/main/assets/history-section.js','utf8');
const doc={body:{innerText:'Coins'},defaultView:{getComputedStyle:()=>({visibility:'visible'})}};
function element(label){
  return {innerText:label,ownerDocument:doc,childElementCount:0,getClientRects:()=>[{}],
    closest:()=>null,querySelector:()=>null,parentElement:{},scrollIntoView(){},click(){this.clicked=true;}};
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
