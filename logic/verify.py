# -*- coding: utf-8 -*-
import re
CHAPTER_RE = re.compile(r'^\s*第\s*[0-9零一二三四五六七八九十百千万两]+\s*[章回节篇]\s*.*$')
D={'零':0,'一':1,'二':2,'三':3,'四':4,'五':5,'六':6,'七':7,'八':8,'九':9,'两':2}
def is_ch(l): return bool(CHAPTER_RE.match(l)) if l else False
def ch_num(t):
    t=re.sub(r'^\s*第\s*','',t)
    m=re.match(r'([0-9]+)',t)
    if m: return int(m.group(1))
    num=re.sub(r'([章回节篇]).*$','',t)
    total=sec=num_=0
    for c in num:
        if c in D: num_=D[c]
        elif c=='十': sec+=(num_ or 1)*10; num_=0
        elif c=='百': sec+=(num_ or 1)*100; num_=0
        elif c=='千': sec+=(num_ or 1)*1000; num_=0
        elif c=='万': total+=(sec+num_)*10000; sec=num_=0
    return total+sec+num_
def parse(text):
    lines=text.replace('\r\n','\n').replace('\r','\n').split('\n')
    out=[];pos=0;idx=0;cur=None
    for l in lines:
        ln=len(l)+1
        if is_ch(l):
            idx+=1;cur={'no':idx,'title':l.strip(),'body':'','start':pos,'end':pos+ln};out.append(cur)
        elif cur is not None:
            cur['body']+=l+'\n';cur['end']=pos+ln
        pos+=ln
    return out
pgc=lambda n:max(1,(n+99)//100)
pgof=lambda n:(n-1)//100
p=f=0
def ck(n,a,e):
    global p,f
    if str(a)==str(e): p+=1;print("PASS",n)
    else: f+=1;print("FAIL",n,"got",a,"want",e)
ck("chNum 33",ch_num("第三十三章 风起"),33)
ck("chNum 7",ch_num("第七章"),7)
ck("chNum 105",ch_num("第一百零五章 决战"),105)
ck("chNum arabic",ch_num("第12章"),12)
ck("chNum 20",ch_num("第二十章"),20)
ck("chNum 100",ch_num("第一百章"),100)
ck("isCh",is_ch("第三十三章 风起"),True)
ck("isCh space",is_ch("  第 三 章 "),True)
ck("notCh",is_ch("他走了出去。"),False)
t="第一章\n内容AAA\n第二章\n不对\n\n第三十三章 风起\n新内容XYZ\n"
cs=parse(t)
ck("count",len(cs),3);ck("no3",cs[2]['no'],3)
ck("body3","新内容XYZ" in cs[2]['body'],True);ck("title1",cs[0]['title'],"第一章")
ck("pageCount100",pgc(100),1);ck("pageCount101",pgc(101),2);ck("pageCount233",pgc(233),3)
ck("pageOf33",pgof(33),0);ck("pageOf100",pgof(100),0);ck("pageOf101",pgof(101),1)
big="".join("第%d章 标题\n正文%d\n"%(i,i) for i in range(1,106))
b=parse(big);ck("big105",len(b),105);ck("big last",b[104]['title'],"第105章 标题")
ck("page of 105 chapters",pgc(len(b)),2)
noch=parse("没有章节的纯文本\n一行两行\n")
ck("no chapter -> empty",len(noch),0)
print("\npass=%d fail=%d"%(p,f))
