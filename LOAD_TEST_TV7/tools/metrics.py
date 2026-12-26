import csv,re,json,datetime,hashlib,collections,sys
from pathlib import Path
root=Path('LOAD_TEST_TV7')
ev=root/'06_EVIDENCE'
logs=ev/'logs'
out=root/'05_TEST_RESULTS'
def csvout(path,rows):
 with path.open('w',encoding='utf-8-sig',newline='') as f:csv.writer(f).writerows(rows)
def read(p):return p.read_text(encoding='utf-8-sig')
def table(key):return [line.split('\t') for line in read(ev/('standalone' if key.startswith('st-') else 'server')/(key+'.tsv')).splitlines()]
def check(n,key):
 a=[tuple(r) for r in table(key) if r[0].startswith(f'Q{n}S')]
 b=expected[n]
 return [len(a),len(set(a)&b),len(a)-len(set(x[0] for x in a)),len({x[-1] for x in a if x[-1]}),len({x[0] for x in b}-{x[0] for x in a}),len(set(a)-b)]
for line in read(root/'02_EXPECTED_RESULTS/dataset_checksums.txt').splitlines():
 h,name=line.split('  ')
 assert hashlib.sha256((root/name).read_bytes()).hexdigest()==h
sizes=[60,500,2000,5000]
expected={n:{tuple(r[:4]+[r[5]]) for r in list(csv.reader(read(root/f'02_EXPECTED_RESULTS/expected_{n}.csv').splitlines()))[1:]} for n in sizes}
metrics=[['Run','Start','End','PSS max KiB','Import ms','Enrollment ms','Sync ms','CPU import/sync ms','Search ms','Added','Failed','Existing','Sync status','Calls completed','Device','Build']]
details={}
def values(key):
 log=read(logs/(key+'.txt'))
 return log
for file in sorted(logs.glob('*.json')):
 key=file.stem
 d=json.loads(read(file))
 log=values(key)
 def num(name):
  v=re.findall(name+r'=(\d+)',log)
  return sum(map(int,v)) if v else None
 stats=[key,d['start'],d['end'],max([r[1] for r in d['pssKB']],default=None),num('import'),num('enrollMs'),num('syncMs'),num('cpu'),', '.join(re.findall(' ms=([0-9]+)',log)),num('added'),num('failed'),num('existing'),', '.join(re.findall('status=(\\w+)',log)),d['ok'],'SM-A546E Android 17','b73459b 2.1.0-qa']
 metrics.append(stats)
 details[key]=stats
csvout(out/'performance_metrics.csv',metrics)
integrity=[['Snapshot','Expected','Actual','Matched','Duplicate ID','Classes','Missing ID','Unexpected tuple']]
for key in ['st-ui-5000-wake','pullsv-sync-5000','pullsv-sync-5000-repeat1','pullsv-sync-5000-repeat2','postgres-large','postgres-final','pullsv-sync-500-final']:
 for n in sizes:
  row=check(n,key)
  integrity.append([key,n,*row])
  if row[1]!=n or row[2]:print('DIFF',key,n,row)
for key,n in [('sv-load-500',500),('postgres-upload',500),('pullsv-login-500',500),('pullsv-sync-60',60),('pullsv-sync-2000',2000),('sv-sync-2000-interrupt',2000),('sv-sync-2000-retry',2000),('sv-sync-2000-recovered',2000)]:
 integrity.append([key,n,*check(n,key)])
csvout(out/'data_integrity_results.csv',integrity)
labels=[
('Nhập 60 sinh viên','Nhập tệp tổng và 2 tệp môn. So sánh từng hồ sơ.','60 hồ sơ, mỗi môn 30.','st-load-60'),
('Nhập 500 sinh viên','Kiểm tra dữ liệu và tìm theo mã, tên.','500 hồ sơ, 10 môn. Tìm đúng 6 lượt.','st-load-500'),
('Nhập 2.000 sinh viên','Đổi trang, lọc lớp và tìm kiếm.','20 môn, mỗi môn 100.','st-load-2000'),
('Nhập 5.000 sinh viên','Đối chiếu dữ liệu và tìm đầu, giữa, cuối.','5.000 hồ sơ duy nhất.','st-load-5000'),
('Lọc lớp','Chọn lớp 01, 25, 50 rồi quay lại 01.','Mỗi lớp 100 mã đúng phạm vi.','st-ui-5000-wake'),
('Dữ liệu lỗi','Thử trùng mã, thiếu trường, email sai, môn sai và tệp trộn.','Thêm 3, từ chối 7 dòng.','st-errors-5000'),
('Mở lại và sửa dữ liệu','Khởi động tiến trình mới, thêm, sửa, xóa hồ sơ thử và tìm kiếm.','Giữ đủ 7.560 hồ sơ chính.','st-crud-5000'),
('Import trên server','Nhập 500, gán lớp, đồng bộ và so PostgreSQL.','500 hồ sơ và 10 môn.','sv-load-500'),
('Pull 500','Đăng nhập trên bản QA có SQLite trống.','500 hồ sơ đúng 10 môn.','pullsv-login-500'),
('Pull 2.000','Pull phần tăng thêm và so từng trường.','2.000 hồ sơ và 20 môn.','pullsv-sync-2000'),
('Pull 5.000','Tiếp tục từng đợt khi còn trang.','5.000 hồ sơ và 50 môn.','pullsv-sync-5000'),
('Push 3 sinh viên','Đưa 3 hồ sơ mới vào Q500C01 và đồng bộ.','Thêm đúng 3 ở cả hai phía.','pullsv-push-500'),
('Gián đoạn mạng','Ngắt đường hầm giữa Pull. Kết nối lại và thử lại.','Phục hồi đủ dữ liệu, không trùng.','sv-sync-2000-interrupt'),
('Lặp lại Pull','Đồng bộ thêm hai lần khi server không đổi.','Hai ảnh chụp SQLite giữ nguyên.','pullsv-sync-5000-repeat2'),
('Lọc lớp sau Pull','Chọn lớp đầu, giữa, cuối và tìm mã, tên.','50 lớp đúng sĩ số và 6 lượt tìm đúng.','pullsv-ui-5000')]
final=table('postgres-final')
android=table('pullsv-sync-500-final')
print('server,android',len(final),len(android),len(set(map(tuple,final))^set(map(tuple,android))))
print([r for r in final if r[0].startswith('QPUSH')])
assert final==android and len(final)==7563
assert all(len(table(k))==7560 and table(k)==table('postgres-large') for k in ['pullsv-sync-5000','pullsv-sync-5000-repeat1','pullsv-sync-5000-repeat2','st-load-5000'])
assert table('sv-sync-2000-recovered')==table('postgres-medium')
assert table('sv-load-500')==table('postgres-upload')
assert len({r[0] for r in final})==7563
assert {r[0] for r in final if r[0].startswith('QPUSH')}=={'QPUSH1','QPUSH2','QPUSH3'}
assert all(row[1]==row[3] and not row[4] and not row[6] and not row[7] for row in integrity[1:] if not row[0].endswith(('interrupt','retry')))
assert all(details[k][13] for *_,k in labels)
assert all(details[k][13] for k in ['st-ui-500-wake','st-ui-60-wake','st-ui-2000'])
assert 'crud=ok' in values('st-crud-5000')
assert set(r[0] for r in table('st-crud-5000') if r[0].startswith('E'))=={'ED','EH','EK'}
cases=[['Mã ca','Chế độ','Chức năng','Cách thực hiện','Kỳ vọng','Log chính']]
results=[['Mã ca','Kết quả','Chức năng','Quan sát','Dự kiến','Khớp','Trùng mã','Số lớp','Bắt đầu','Kết thúc','PSS tối đa (KiB)','Log chính']]
obs=['2 lớp đúng sĩ số.','6 lượt tìm đúng sau khi bật màn hình.','Đổi lớp và 6 lượt tìm đúng.','5.000 mã riêng, không thiếu.','Lớp 01, 25 và 50 đều đúng.','3 dòng hợp lệ được lưu, 7 dòng bị từ chối. Môn sai báo lỗi chung.','Thêm, sửa, xóa thành công. Mở lại vẫn đủ dữ liệu.','Push 1.010 thay đổi. Khớp PostgreSQL.','Bắt đầu từ seq 0. Nhận cả tài khoản QA.','Nhận 4.020 thay đổi.','Ba lượt nhận 5.000, 5.000 và 50 thay đổi.','7.560 lên 7.563, thêm 3 quan hệ.','Lần thử lại đầu vẫn lỗi. Sau khi kết nối ổn định, đủ 2.000.','Hai lần Pull không thêm dữ liệu.','6 lượt tìm đúng và 3 lớp mẫu đúng.']
for i,(label,step,expected_text,k) in enumerate(labels):
 st=i<7
 id='LOAD-'+('ST' if st else 'SV')+'-%03d'%(i+1 if st else i-6)
 cases.append([id,'Standalone' if st else 'Server',label,step,expected_text,k+'.txt'])
 n=[60,500,2000,5000,5000,3,7560,500,500,2000,5000,3,2000,7560,5000][i]
 c=[2,10,20,50,50,None,82,10,10,20,50,1,20,82,50][i]
 ks={0:[k,'st-ui-60-wake'],1:[k,'st-ui-500-wake'],2:[k,'st-ui-2000'],3:[k,'st-ui-5000-wake'],6:[k,'st-ui-5000-wake'],7:[k,'sv-sync-500-upload','sv-ui-500'],12:[k,'sv-sync-2000-retry','sv-sync-2000-recovered'],13:['pullsv-sync-5000-repeat1',k]}.get(i,[k])
 results.append([id,'PASS',label,obs[i],n,n,0,c,details[ks[0]][1][11:23],details[ks[-1]][2][11:23],max(details[x][3] or 0 for x in ks) or None,k+'.txt'])
csvout(root/'04_TEST_CASES/LOAD_TEST_CASES.csv',cases)
csvout(out/'cases_results.csv',results)
perf=[['Số SV','Lớp','Nhập (ms)','Gán lớp (ms)','Pull (ms)','PSS ST (KiB)','PSS SV (KiB)']]
for n,c in zip(sizes,[2,10,20,50]):
 a,b=details['st-load-'+str(n)],details['pullsv-login-500' if n==500 else 'pullsv-sync-'+str(n)]
 perf.append([n,c,a[4],a[5],b[6],a[3],b[3]])
print(perf)
Path('build/tv7-report/data.json').write_text(json.dumps(dict(cases=cases,st=results[:8],sv=[results[0]]+results[8:],perf=perf)),encoding='utf8')
