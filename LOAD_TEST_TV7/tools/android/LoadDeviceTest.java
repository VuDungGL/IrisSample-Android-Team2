package com.iritech.irissample;
import android.app.Instrumentation;
import android.content.*;
import android.database.Cursor;
import android.os.*;
import android.widget.Spinner;
import androidx.test.platform.app.InstrumentationRegistry;
import com.iritech.irissample.database.face.FaceRepository;
import com.iritech.irissample.sync.data.*;
import com.iritech.irissample.sync.api.RetrofitSyncApi;
import com.iritech.irissample.sync.manager.SyncManager;
import com.iritech.irissample.sync.util.SyncLogger;
import com.iritech.irissample.auth.*;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

public class LoadDeviceTest {
 final Instrumentation ins=InstrumentationRegistry.getInstrumentation();
 final Context ctx=ins.getTargetContext();
 final Bundle args=InstrumentationRegistry.getArguments();
 final DatabaseHelper db=DatabaseHelper.getInstance(ctx);
 final AndroidSyncPrefs prefs=new AndroidSyncPrefs(ctx);
 final String email="load7@example.org";
 final String op=args.getString("op","local");
 final int n=Integer.parseInt(args.getString("size","60"));
 final int count=n==60?2:n==500?10:n==2000?20:50;
 void log(String msg){
  Bundle out=new Bundle();
  out.putString("stream","\nTV7 "+msg+"\n");
  ins.sendStatus(2,out);
 }
 long now(){return SystemClock.elapsedRealtime();}
 String course(int i){return String.format(Locale.ROOT,"Q%dC%02d",n,i);}
 StudentCsvParser.Result parse(String file)throws Exception{
  try(InputStream f=ins.getContext().getAssets().open(file+".csv")){return StudentCsvReader.read(f);}
 }
 StudentImport.Result save(String file,String sub)throws Exception{
  return StudentImport.save(parse(file),FaceRepository.getInstance(ctx),sub,()->AccessPolicy.can(db,AccessPolicy.Action.STUDENT_IMPORT,sub));
 }
 void dump()throws Exception{
  try(Cursor c=db.getReadableDatabase().rawQuery("SELECT s.student_id,s.full_name,s.phone,s.email,e.subject_id FROM students s LEFT JOIN enrollments e ON s.student_id=e.student_id WHERE s.deleted_at IS NULL ORDER BY s.student_id",null);
      PrintWriter w=new PrintWriter(ctx.openFileOutput("results.tsv",0))){
   while(c.moveToNext()){
    for(int i=0;i<5;i++){if(i>0)w.print("\t");if(!c.isNull(i))w.print(c.getString(i));}
    w.println();
   }
   log("rows="+c.getCount());
  }
 }
 void load()throws Exception{
  for(int k=1;k<=count;k++){
   String owner=db.getAdminIdByEmail(email);
   if(!db.isSubjectOwnedByAdmin(course(k),owner))assertTrue(db.createSubject(course(k),course(k),"07:00",owner,owner)>=0);
  }
  long start=now(),cpu=android.os.Process.getElapsedCpuTime();
  StudentImport.Result r=save("students_"+n,null);
  log("import="+(now()-start)+" cpu="+(android.os.Process.getElapsedCpuTime()-cpu)+" added="+r.added+" failed="+r.failed+" existing="+r.existing);
  if(r.failed>0)log("example="+r.errors.get(0));
  int enrolled=0,failed=0;
  start=now();
  for(int i=1;i<=count;i++){
   StudentImport.Result s=save("by_course/"+course(i),course(i));
   enrolled+=s.enrolled;failed+=s.failed;
  }
  log("enrollMs="+(now()-start)+" enrolled="+enrolled+" failed="+failed);
 }
 void ui()throws Exception{
  StudentListActivity a=(StudentListActivity)ins.startActivitySync(new Intent(ctx,StudentListActivity.class).putExtra("USER_EMAIL",email).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  Spinner sp=a.findViewById(R.id.spinnerStudentCourse);
  for(int i=0;i<100 && (!sp.isEnabled()||a.filteredStudentIds.size()<n);i++){Thread.sleep(100);ins.waitForIdleSync();}
  log("list="+a.filteredStudentIds.size());
  assertTrue(a.filteredStudentIds.size()>=n);
  ins.runOnMainSync(()->log("pageNext="+a.findViewById(R.id.btnNextStudentPage).performClick()));
  ins.waitForIdleSync();
  for(int k:new int[]{1,count/2,count,1}){
   int pos=0;
   for(int i=1;i<sp.getCount();i++)if(sp.getItemAtPosition(i).toString().contains("("+course(k)+")"))pos=i;
   assertTrue(pos>0);
   int index=pos;
   ins.runOnMainSync(()->sp.setSelection(index));
   Thread.sleep(220);ins.waitForIdleSync();
   log("course="+course(k)+" size="+a.filteredStudentIds.size());
   assertEquals(n/count,a.filteredStudentIds.size());
   for(String id:a.filteredStudentIds){
    assertTrue(id.startsWith("Q"+n+"S"));
    assertEquals(k,(Integer.parseInt(id.split("S")[1])-1)/(n/count)+1);
   }
   if(k==count)ins.runOnMainSync(()->{
    android.view.View v=a.getWindow().getDecorView();
    android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(v.getWidth(),v.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
    v.draw(new android.graphics.Canvas(b));
    try(FileOutputStream f=ctx.openFileOutput("list.png",0)){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,f);}catch(Exception e){throw new RuntimeException(e);}
   });
  }
  ins.runOnMainSync(()->sp.setSelection(0));
  Thread.sleep(250);ins.waitForIdleSync();
  for(int i:new int[]{1,n/2,n}){
   String id=String.format(Locale.ROOT,"Q%dS%04d",n,i);
   for(String term:new String[]{id,FaceRepository.getInstance(ctx).students().getById(id).fullName}){
    long t=now();
    ins.runOnMainSync(()->a.edtSearch.setText(term));
    ins.waitForIdleSync();
    log("search="+term+" ms="+(now()-t)+" hits="+a.filteredStudentIds.size());
    assertEquals(Collections.singletonList(id),a.filteredStudentIds);
   }
  }
  ins.runOnMainSync(a::finish);
 }
 void sync(){
  SQLiteSyncRepository repo=new SQLiteSyncRepository(ctx);
  SyncManager m=new SyncManager(new RetrofitSyncApi(prefs),repo,prefs,new SyncLogger.ConsoleLogger());
  for(int i=0;i<6;i++){
   long seq=repo.getLastSeq(),t=now(),cpu=android.os.Process.getElapsedCpuTime();
   com.iritech.irissample.sync.model.SyncResult r=m.sync();
   log("syncMs="+(now()-t)+" cpu="+(android.os.Process.getElapsedCpuTime()-cpu)+" startSeq="+seq+" seq="+repo.getLastSeq()+" status="+r.getStatus()+" push="+r.getPushedCount()+" pull="+r.getPulledCount()+" failed="+r.getFailedCount()+" pending="+repo.getPendingCount()+" error="+r.getErrorType());
   if(repo.getLastSeq()==seq||r.getPulledCount()<5000)break;
  }
 }
 @org.junit.Test public void runLoad()throws Exception{
  assertTrue(ctx.getPackageName().startsWith("com.iritech.android.irissample.loadtv7"));
  boolean server=ctx.getPackageName().endsWith("sv");
  if(!server && !db.isSuperAdminExists())assertTrue(db.insertSuperAdmin(email,UUID.randomUUID().toString(),"Load QA","","","",null,""));
  if(op.equals("login")){
   String url=args.getString("url");
   AuthApi auth=new retrofit2.Retrofit.Builder().baseUrl(url).addConverterFactory(retrofit2.converter.gson.GsonConverterFactory.create()).build().create(AuthApi.class);
   retrofit2.Response<LoginResponse> response=auth.login(new LoginRequest(email,args.getString("pw"))).execute();
   log("login="+response.code()+" url="+url);
   LoginResponse r=response.body();assertNotNull(r);
   prefs.setServerUrl(url);prefs.setServerMode(true);
   assertTrue(prefs.saveServerLogin(r.accessToken,r.refreshToken,r.admin.adminId));
   prefs.setAutoSyncEnabled(false);
  }
  AccessPolicy.signIn(email);
  log("op="+op+" server="+prefs.isServerMode()+" size="+n+" apk="+BuildConfig.VERSION_NAME);
  assertEquals(server,prefs.isServerMode());
  try{
   switch(op){
    case "load":load();break;
    case "ui":ui();break;
    case "login":case "sync":sync();break;
    case "push":log(save("students_push",course(1)).summary());sync();break;
    case "errors":
     for(String f:new String[]{"duplicate_id","missing_fields","invalid_email","invalid_class","mixed_valid_invalid"}){
      StudentImport.Result r=save("students_"+f,f.equals("invalid_class")?"NO_COURSE":null);
      log(f+" added="+r.added+" failed="+r.failed+" existing="+r.existing+" "+r.errors);
     }
     break;
    case "crud":
     com.iritech.irissample.database.StudentEntity s=parse("students_push").students.get(0);
     FaceRepository repo=FaceRepository.getInstance(ctx);
     assertTrue(repo.insertStudentWithoutFace(s));s.fullName="Updated QA";repo.saveStudent(s,null,true,false);
     assertEquals(s.fullName,repo.students().getById(s.studentId).fullName);
     assertTrue(db.deleteStudent(s.studentId));log("crud=ok");break;
   }
  }finally{dump();}
 }
}
