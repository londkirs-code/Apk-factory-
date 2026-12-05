const assert = require('node:assert/strict');
const {readFileSync} = require('node:fs');
const vm = require('node:vm');
const code = readFileSync(__dirname+'/../app/src/main/assets/collect.js','utf8');
const collector = readFileSync(__dirname+'/../app/src/main/java/il/co/londkirs/coinpocket/Collector.java','utf8');
const assertTiming = pattern => assert.match(collector, pattern);
assertTiming(/allowTime\(probe\?60000:200000\)/);
assertTiming(/firstConfirmedBalance=result[\s\S]*?allowTime\(200000\)/);
const button = (label) => ({
  textContent:label, innerText:label, clicks:0, children:[],
  getBoundingClientRect(){return {width:20}}, getAttribute(){return null},
  querySelectorAll(){return this.children}, click(){this.clicks++}
});
const daily=button('Daily coins'), sponsored=button('Collect now +1'), claim=button('Collect now +50');
let checked=false, balance=107, worth='₪3.56';
const context = {
  location:new URL('https://m.aliexpress.com/p/coin-index/index.html'),
  getComputedStyle:()=>({visibility:'visible'}), window:{}, accountOnly:false,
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
