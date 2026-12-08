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
assert.equal(select(0),'wait');assert.equal(arrow.clicked,true);assert.equal(balance.clicked,undefined);
opened=true;
tabs.forEach((tab,index)=>{assert.equal(select(index),'selected');assert.equal(tab.clicked,true);});
console.log('PASS: balance arrow and all four site filters');
