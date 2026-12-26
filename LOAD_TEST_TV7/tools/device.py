from pathlib import Path
import subprocess as sp,sys,re,json,datetime,time,os,csv,collections,threading,hashlib
root=Path(__file__).resolve().parents[1]
ev=root/'06_EVIDENCE'
mode=sys.argv[1]
pkg='com.iritech.android.irissample.loadtv7'+mode
adb=[os.environ['LOCALAPPDATA']+'/Android/Sdk/platform-tools/adb.exe','-s','R5CW3012R5M']
def cmd(*args):
 return sp.check_output(args,timeout=45)
def shell(*args):
 return cmd(*adb,'shell',*args).decode('utf8','replace').strip()
def stamp():return datetime.datetime.now().astimezone().isoformat(timespec='milliseconds')
where=ev/('standalone' if mode=='st' else 'server')
def run(name):
 op,ns,*rest=name.split('-')
 n=int(ns)
 key=mode+'-'+name
 file=ev/'logs'/(key+'.txt')
 if file.exists():raise ValueError('already tested '+key)
 extra=[]
 if op=='login':
  url=(where/'url.txt').read_text().strip()
  extra=['-e','url',url,'-e','pw',cmd('docker','exec','tv7load21-api-1','cat','/tmp/load_key').decode().strip()]
 start=stamp()
 proc=sp.Popen(adb+['shell','am','instrument','-w','-e','class','com.iritech.irissample.LoadDeviceTest','-e','op',op,'-e','size',ns,*extra,pkg+'.test/androidx.test.runner.AndroidJUnitRunner'],stdout=sp.PIPE,stderr=sp.STDOUT)
 samples=[]
 def profile():
  while proc.poll() is None:
   s=shell('dumpsys','meminfo',pkg)
   m=re.search(r'TOTAL PSS:\s+(\d+)',s)
   if m:samples.append([stamp(),int(m[1])])
   time.sleep(.75)
 t=threading.Thread(target=profile,daemon=True);t.start()
 log=proc.communicate(timeout=1500)[0].decode('utf8','replace')
 end=stamp()
 t.join(3)
 file.write_text(log,encoding='utf8')
 print(key, re.findall('TV7 .*',log),log[-380:] if 'OK (1 test)' not in log else 'OK',flush=True)
 stats=dict(start=start,end=end,pssKB=samples,ok='OK (1 test)' in log)
 if 'TV7 rows=' in log:
  raw=cmd(*adb,'exec-out','run-as',pkg,'cat','files/results.tsv')
  (where/(key+'.tsv')).write_bytes(raw)
  actual=[x.split('\t') for x in raw.decode().splitlines() if x.startswith('Q'+ns+'S')]
  with (root/f'02_EXPECTED_RESULTS/expected_{n}.csv').open(encoding='utf-8-sig') as f:
   expected=[r[:4]+[r[5]] for r in list(csv.reader(f))[1:]]
  stats.update(actual=len(actual),matches=len(set(map(tuple,actual))&set(map(tuple,expected))),duplicates=len(actual)-len({r[0] for r in actual}),classes=len(set(r[-1] for r in actual)))
  print({k:v for k,v in stats.items() if k!='pssKB'},flush=True)
 if op=='ui' and stats['ok'] and 'course=Q' in log:
  img=cmd(*adb,'exec-out','run-as',pkg,'cat','files/list.png')
  if img.startswith(b'\x89PNG'):(ev/'screenshots'/(key+'.png')).write_bytes(img)
 file.with_suffix('.json').write_text(json.dumps(stats,indent=1))
for name in sys.argv[2:]:run(name)
