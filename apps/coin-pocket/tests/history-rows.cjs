const vm=require('node:vm'), assert=require('node:assert/strict'), fs=require('node:fs');
let filter,title,date,amount,order;
const body={innerText:'Only shows records from the past year'};
const node=text=>({innerText:text,childElementCount:0,getClientRects:()=>[1],closest:()=>null,scrollIntoView(){}});
const doc={body,defaultView:{getComputedStyle:()=>({visibility:'visible'})},querySelectorAll(selector){
  if(selector==='iframe')return [];
  const leaf=node(date);leaf.parentElement=node([title,order,date,amount].filter(Boolean).join('\n'));
  leaf.parentElement.parentElement=body;return [node(filter),leaf];
}};
const read=vm.runInNewContext(fs.readFileSync(__dirname+'/../app/src/main/assets/history-rows.js','utf8'),{document:doc});
for(const [i,f,t,n] of [[0,'All','App daily check-in','+50'],[1,'Earned','Coin page task','+1'],[2,'Used','Refund: Coins reclaimed','-10'],[3,'Expired','Expired','140']]){
  filter=f;title=t;amount=n;date='Dec 8, 2026 11:39';order=i===2?'Order ID: 123456789012345678':'';
  const row=read(i).rows[0];assert.equal(row.date,date);assert.equal(row.title,t);assert.equal(row.amount,n);assert.equal(row.order,i===2?'123456789012345678':'');
}
filter='Earned';assert.equal(read(1),null);
console.log('PASS: native ledger row data for all four categories and delayed filter changes');
