import subprocess as sp,time,sys,datetime
from pathlib import Path
base=Path(__file__).resolve().parent
log=base.parent/'06_EVIDENCE/logs/interruption.txt'
def record(msg):
 with log.open('a') as f:f.write(datetime.datetime.now().astimezone().isoformat()+' '+msg+'\n')
def run(name):
 return sp.Popen([sys.executable,'-X','utf8',str(base/'device.py'),'sv','sync-2000-'+name])
p=run('interrupt')
time.sleep(5)
if p.poll() is None:
 cmd=['docker','network','disconnect','tv7load21_default','tv7load21-tunnel']
 try:
  sp.run(cmd,check=True)
  record('QA tunnel disconnected')
  try:p.wait(35)
  except sp.TimeoutExpired:pass
 finally:
  cmd[2]='connect'
  sp.run(cmd,check=True)
  record('QA tunnel reconnected')
p.wait()
time.sleep(6)
run('retry').wait()
