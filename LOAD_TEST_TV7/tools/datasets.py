from pathlib import Path
import csv,hashlib,json,random,re
root=Path(__file__).resolve().parents[1]
data,exp,guide=[root/x for x in ('01_DATASETS','02_EXPECTED_RESULTS','03_IMPORT_GUIDE')]
for name in ('01_DATASETS/by_course','02_EXPECTED_RESULTS','03_IMPORT_GUIDE','04_TEST_CASES','05_TEST_RESULTS','06_EVIDENCE/standalone','06_EVIDENCE/server','06_EVIDENCE/logs','06_EVIDENCE/screenshots','07_REPORT'):
 (root/name).mkdir(parents=True,exist_ok=True)
head=['student_id','full_name','phone','email','photo_path']
manifest={'seed':71221,'datasets':{}}
rng=random.Random(manifest['seed'])
def save(f,cols,rows):
 with f.open('w',encoding='utf-8-sig',newline='') as out:
  w=csv.writer(out)
  w.writerow(cols)
  w.writerows(rows)
def read(p):
 with p.open(encoding='utf-8-sig',newline='') as f:
  return list(csv.reader(f))
allids=set()
for n,c in [(60,2),(500,10),(2000,20),(5000,50)]:
 rows=[]
 per=n//c
 groups={}
 for k in range(c):
  sub=f'Q{n}C{k+1:02}'
  chunk=[]
  for j in range(per):
   i=k*per+j+1
   sid=f'Q{n}S{i:04}'
   chunk.append([sid,rng.choice(['Sinh Viên','Học Viên','Sinh Viên Mẫu'])+' '+sid,'000'+str(len(allids)+1).zfill(7),sid.lower()+'@example.invalid',''])
   assert sid not in allids
   allids.add(sid)
  groups[sub]=per
  save(data/'by_course'/(sub+'.csv'),head,chunk)
  rows+=chunk
 save(data/f'students_{n}.csv',head,rows)
 save(exp/f'expected_{n}.csv',head+['subject_id','expected_total'],[r+[f'Q{n}C{i//per+1:02}',n] for i,r in enumerate(rows)])
 actual=read(data/f'students_{n}.csv')
 assert actual[0]==head and len(actual)==n+1
 assert actual[1:]==sum([read(data/'by_course'/(k+'.csv'))[1:] for k in groups],[])
 assert all(len(r)==5 and r[0] and r[1] and re.fullmatch('0[0-9]{9}',r[2]) and re.fullmatch(r'[^@\s]+@[^@\s]+\.[^@\s]+',r[3]) for r in actual[1:])
 manifest['datasets'][n]=dict(students=n,classes=c,per_class=groups)
 print(n,c,'ok')
def err(i,name='Mẫu Thử',email=''):
 return [i,name,'',email,'']
for key,rows in dict(duplicate_id=[err('ED'),err('ED')],missing_fields=[err(''),err('EE','')],invalid_email=[err('EF',email='bad@')],invalid_class=[err('EG')],mixed_valid_invalid=[err('EH'),err('EI',''),err('EJ',email='bad'),err('EK')],push=[err('QPUSH1'),err('QPUSH2'),err('QPUSH3')]).items():
 save(data/f'students_{key}.csv',head,rows)
 assert read(data/f'students_{key}.csv')==[head]+rows
(exp/'dataset_manifest.json').write_text(json.dumps(manifest,indent=2))
(exp/'dataset_checksums.txt').write_text(''.join(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.relative_to(root).as_posix()+'\n' for p in sorted([*data.rglob('*.csv'),*exp.glob('*.csv'),exp/'dataset_manifest.json'])))
print('unique',len(allids))
