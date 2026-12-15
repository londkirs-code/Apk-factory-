import sqlite3,sys
db=sqlite3.connect(':memory:')
db.executescript("""
create table thread(k,addr,title,lastid,total,device);
create table msg(_id,k,body,t,kind);
create table person(_id,n,tel,mail,org,keys);
insert into thread values ('p:0500000000','+972500000000','ישן',2,2,'טל כהן'),('s:ramilevy','RamiLevy','RamiLevy',3,1,null),('s:bank1','Bank1','Bank1',4,1,null),('p:123','123','123',5,1,null);
insert into msg values(1,'p:0500000000','קודם',1,1),(2,'p:0500000000','קוד חדש!',2,1),(3,'s:ramilevy','קוד חדשני',3,1),(4,'s:bank1','[*?]',4,1),(5,'p:123','שלום',5,1);
insert into person values(1,'טל כהן','0500000000','','','p:0500000000 ');
""")
results={}
for line in sys.stdin:
    p,f,e,q,sql,*args=line.rstrip('\n').split('\t')
    if not q and p=='0':args=[]
    rows=db.execute(sql,args).fetchall()
    results[int(p),int(f),int(e=='true'),q]=rows
def check(q,ids,f=0,e=1,p=0):
    rows=results[p,f,e,q]
    assert [x[0] for x in rows]==ids,(q,ids,rows)
check('',[5,4,3,2])
check('',[5,2],1)
check('',[4,3],2)
check('קוד',[3,2])
check('קוד',[3,2,1],e=0)
check('קוד',[2],1)
check('קוד',[3],2)
check('קוד חדש',[2])
check('קוד',[2],p=2)
check('טל',[2])
check('טל',[1],p=1)
check('0500000000',[2])
check('+972 50-0000000',[2])
check('+972 50-0000000',[1],p=1)
check('0000',[])
check('0000',[2],e=0)
check('Rami',[])
check('Rami',[3],e=0)
check('RAMILEVY',[3],2)
check('RAMILEVY',[],1)
check('Bank1',[4],2)
check('[*?]',[4])
check('123',[5],1)
assert results[0,0,1,'טל'][0][1]=='טל כהן'
print(len(results),'SQLite queries passed')
