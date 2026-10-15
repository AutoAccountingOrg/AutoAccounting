#!/usr/bin/env python3
# 按模块汇总 JaCoCo 行覆盖率：先运行 ./gradlew jacocoAggregateReport
import csv,os,re,collections,sys
root=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
mods={'app':'app','hook':'hook','client':'client','server':'server','theme':'theme/lib','ocr':'ocr','shell':'shell','tap':'tap'}
pkg2mod={}
for m,d in mods.items():
    for dp,_,fs in os.walk(os.path.join(root,d,'src/main')):
        for f in fs:
            if f.endswith(('.kt','.java')):
                mm=re.search(r'^package\s+([\w.]+)',open(os.path.join(dp,f),errors='ignore').read(),re.M)
                if mm: pkg2mod.setdefault(mm.group(1),set()).add(m)
cov=collections.defaultdict(lambda:[0,0])
for r in csv.DictReader(open(root+'/build/reports/jacoco/aggregate/report.csv')):
    ms=pkg2mod.get(r['PACKAGE'],{'?'}); m=sorted(ms)[0] if len(ms)==1 else '+'.join(sorted(ms))
    cov[m][0]+=int(r['LINE_COVERED']); cov[m][1]+=int(r['LINE_MISSED'])
tc=tm=0
for m,(c,mi) in sorted(cov.items()):
    tc+=c; tm+=mi; print(f"{m:12} {c:6}/{c+mi:6} lines  {100*c/max(1,c+mi):5.1f}%")
print(f"{'TOTAL':12} {tc:6}/{tc+tm:6} lines  {100*tc/max(1,tc+tm):5.1f}%")
