from pathlib import Path
import subprocess as sp,sys,json,csv,io
root=Path(__file__).resolve().parents[1]
where=root/'06_EVIDENCE/server'
task=sys.argv[1]
if task=='snapshot':
 sql="COPY (SELECT s.student_id,s.full_name,s.phone,s.email,e.subject_id FROM students s LEFT JOIN enrollments e ON s.student_id=e.student_id and e.deleted_at IS NULL WHERE s.deleted_at IS NULL ORDER BY s.student_id) TO STDOUT"
 raw=sp.check_output(['docker','exec','tv7load21-db-1','psql','-U','postgres','-d','tv7load','-c',sql]).decode().replace('\\N','')
 (where/('postgres-'+sys.argv[2]+'.tsv')).write_text(raw,encoding='utf8')
 print(len(raw.splitlines()),raw[:120])
 sys.exit()
code="""from app import create_app,db
from app.models import Admin,Student,Subject,Enrollment
from app.auth import hash_password_sha256
import secrets,json,sys
app=create_app()
with app.app_context():
 assert db.engine.url.database=='tv7load'
 owner='TV7ADMIN'
 if not Admin.query.get(owner):
  pw=secrets.token_hex(16)
  with open('/tmp/load_key','x') as out:out.write(pw)
  db.session.add(Admin(admin_id=owner,email='load7@example.org',password=hash_password_sha256(pw),full_name='Load QA',role='SUPER_ADMIN',admin_code='LOAD7',is_first_login=0))
  db.session.commit()
 rows=json.load(sys.stdin)
 for sub in sorted({r['course'] for r in rows}):
  db.session.add(Subject(subject_id=sub,subject_name=sub,instructor_id=owner,created_by=owner,subject_status='ASSIGNED',time_slot='07:00'))
 db.session.flush()
 db.session.add_all([Student(student_id=r['student_id'],full_name=r['full_name'],email=r['email'],phone=r['phone']) for r in rows])
 db.session.flush()
 db.session.add_all([Enrollment(student_id=r['student_id'],subject_id=r['course'],enrollment_status='Enrolled') for r in rows])
 db.session.commit()
 print('students',Student.query.count(),'courses',Subject.query.count(),'enrollments',Enrollment.query.count())
"""
rows=[]
if task!='admin':
 for f in sorted((root/'01_DATASETS/by_course').glob('Q'+task+'C*.csv')):
  with f.open(encoding='utf-8-sig') as inp:rows.extend(dict(r,course=f.stem) for r in csv.DictReader(inp))
 assert len(rows)==int(task)
sp.run(['docker','exec','-i','tv7load21-api-1','python','-c',code],input=json.dumps(rows).encode(),check=True)
