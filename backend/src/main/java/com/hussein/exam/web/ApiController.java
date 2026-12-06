package com.hussein.exam.web;

import com.hussein.exam.service.AuthService;
import com.hussein.exam.web.AuthController.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {
  private final JdbcTemplate db; private final AuthService auth;
  public ApiController(JdbcTemplate db,AuthService auth){this.db=db;this.auth=auth;}
  private UserResponse me(String h){return auth.requireUser(h==null?null:h.replaceFirst("(?i)^Bearer\\s+",""));}
  private void role(UserResponse u,String... roles){if(Arrays.stream(roles).noneMatch(u.role()::equals)) throw new SecurityException("ليس لديك صلاحية لتنفيذ هذه العملية.");}
  private Map<String,Object> map(Object... kv){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<kv.length;i+=2)m.put((String)kv[i],kv[i+1]);return m;}
  private String id(){return UUID.randomUUID().toString();}
  private Map<String,Object> quizRow(java.sql.ResultSet r)throws java.sql.SQLException{return map("id",r.getString("id"),"title",r.getString("title"),"description",r.getString("description"),"durationMinutes",r.getInt("duration_minutes"),"published",r.getInt("published")==1,"subjectId",r.getString("subject_id"),"subjectName",r.getString("subject_name"),"createdAt",r.getString("created_at"));}

  public record SubjectRequest(@NotBlank @Size(max=100) String name,String description){}
  public record QuizRequest(@NotBlank @Size(max=160) String title,String description,@NotBlank String subjectId,@Min(1) @Max(600) int durationMinutes){}
  public record QuestionRequest(@NotBlank String body,@DecimalMin("0.1") double points,@NotEmpty @Size(min=2,max=8) List<@NotBlank String> options,@Min(0) int correctIndex){}
  public record AnswerRequest(@NotBlank String optionId){}
  public record TeacherRequest(String note){}
  public record ReviewRequest(@Pattern(regexp="APPROVED|REJECTED") String status){}

  @GetMapping("/me") public UserResponse profile(@RequestHeader(value="Authorization",required=false) String h){return me(h);}
  @PostMapping("/auth/logout") public Map<String,String> logout(@RequestHeader(value="Authorization",required=false) String h){auth.logout(h==null?null:h.replaceFirst("(?i)^Bearer\\s+",""));return Map.of("message","تم تسجيل الخروج.");}

  @PostMapping("/teacher-requests") public Map<String,Object> teacherRequest(@RequestHeader(value="Authorization",required=false) String h,@RequestBody TeacherRequest req){
    var u=me(h);role(u,"STUDENT");String requestId=id();
    db.update("INSERT INTO teacher_requests(id,user_id,note,status) VALUES(?,?,?,'PENDING') ON CONFLICT(user_id) DO UPDATE SET note=excluded.note,status='PENDING',created_at=CURRENT_TIMESTAMP",requestId,u.id(),req.note());
    return map("status","PENDING","message","تم إرسال طلب اعتماد المعلم.");
  }
  @GetMapping("/admin/teacher-requests") public List<Map<String,Object>> teacherRequests(@RequestHeader(value="Authorization",required=false) String h){
    role(me(h),"ADMIN");
    return db.query("SELECT r.id,r.user_id,r.note,r.status,r.created_at,u.full_name,u.email FROM teacher_requests r JOIN users u ON u.id=r.user_id WHERE r.status='PENDING' ORDER BY r.created_at",
      (rs,n)->map("id",rs.getString(1),"userId",rs.getString(2),"note",rs.getString(3),"status",rs.getString(4),"createdAt",rs.getString(5),"name",rs.getString(6),"email",rs.getString(7)));
  }
  @PostMapping("/admin/teacher-requests/{id}/review") public Map<String,String> review(@RequestHeader(value="Authorization",required=false) String h,@PathVariable String id,@Valid @RequestBody ReviewRequest req){
    role(me(h),"ADMIN");String newRole=req.status().equals("APPROVED")?"TEACHER":"STUDENT";
    int changed=db.update("UPDATE teacher_requests SET status=?,reviewed_at=CURRENT_TIMESTAMP WHERE id=?",req.status(),id);
    if(changed==0) throw new NoSuchElementException("الطلب غير موجود.");
    db.update("UPDATE users SET role=? WHERE id=(SELECT user_id FROM teacher_requests WHERE id=?)",newRole,id);
    return Map.of("message",req.status().equals("APPROVED")?"تم اعتماد حساب المعلم.":"تم رفض الطلب.");
  }

  @GetMapping("/subjects") public List<Map<String,Object>> subjects(@RequestHeader(value="Authorization",required=false) String h){
    var u=me(h);String sql=u.role().equals("TEACHER")?"SELECT id,name,description FROM subjects WHERE teacher_id=? ORDER BY created_at DESC":"SELECT id,name,description FROM subjects ORDER BY name";
    return u.role().equals("TEACHER")?db.query(sql,(r,n)->map("id",r.getString(1),"name",r.getString(2),"description",r.getString(3)),u.id()):db.query(sql,(r,n)->map("id",r.getString(1),"name",r.getString(2),"description",r.getString(3)));
  }
  @PostMapping("/subjects") public Map<String,Object> createSubject(@RequestHeader(value="Authorization",required=false) String h,@Valid @RequestBody SubjectRequest req){
    var u=me(h);role(u,"TEACHER");String id=id();db.update("INSERT INTO subjects(id,name,description,teacher_id) VALUES(?,?,?,?)",id,req.name().trim(),req.description(),u.id());return map("id",id,"name",req.name(),"description",req.description());
  }

  @GetMapping("/quizzes") public List<Map<String,Object>> quizzes(@RequestHeader(value="Authorization",required=false) String h){
    var u=me(h);
    String sql="SELECT q.*,s.name subject_name FROM quizzes q JOIN subjects s ON s.id=q.subject_id "+(u.role().equals("TEACHER")?"WHERE s.teacher_id=?":u.role().equals("STUDENT")?"WHERE q.published=1":"")+" ORDER BY q.created_at DESC";
    return u.role().equals("TEACHER")?db.query(sql,(r,n)->quizRow(r),u.id()):db.query(sql,(r,n)->quizRow(r));
  }
  @PostMapping("/quizzes") public Map<String,Object> createQuiz(@RequestHeader(value="Authorization",required=false) String h,@Valid @RequestBody QuizRequest req){
    var u=me(h);role(u,"TEACHER");Integer owns=db.queryForObject("SELECT COUNT(*) FROM subjects WHERE id=? AND teacher_id=?",Integer.class,req.subjectId(),u.id());
    if(owns==null||owns==0) throw new SecurityException("المادة غير تابعة لحسابك.");
    String id=id();db.update("INSERT INTO quizzes(id,title,description,subject_id,duration_minutes,created_by) VALUES(?,?,?,?,?,?)",id,req.title().trim(),req.description(),req.subjectId(),req.durationMinutes(),u.id());
    return map("id",id,"title",req.title(),"subjectId",req.subjectId(),"durationMinutes",req.durationMinutes(),"published",false);
  }
  private void ownsQuiz(UserResponse u,String quizId){Integer n=db.queryForObject("SELECT COUNT(*) FROM quizzes q JOIN subjects s ON s.id=q.subject_id WHERE q.id=? AND s.teacher_id=?",Integer.class,quizId,u.id());if(n==null||n==0)throw new SecurityException("الامتحان غير تابع لحسابك.");}
  @PostMapping("/quizzes/{id}/questions") public Map<String,Object> addQuestion(@RequestHeader(value="Authorization",required=false) String h,@PathVariable String id,@Valid @RequestBody QuestionRequest req){
    var u=me(h);role(u,"TEACHER");ownsQuiz(u,id);if(req.correctIndex()>=req.options().size())throw new IllegalArgumentException("رقم الإجابة الصحيحة غير صحيح.");
    Integer order=db.queryForObject("SELECT COUNT(*) FROM questions WHERE quiz_id=?",Integer.class,id);String qid=id();
    db.update("INSERT INTO questions(id,quiz_id,body,points,sort_order) VALUES(?,?,?,?,?)",qid,id,req.body().trim(),req.points(),order);
    for(int i=0;i<req.options().size();i++)db.update("INSERT INTO options(id,question_id,body,is_correct,sort_order) VALUES(?,?,?,?,?)",id(),qid,req.options().get(i),i==req.correctIndex()?1:0,i);
    return map("id",qid,"message","تم حفظ السؤال.");
  }
  @PostMapping("/quizzes/{id}/publish") public Map<String,String> publish(@RequestHeader(value="Authorization",required=false) String h,@PathVariable String id){
    var u=me(h);role(u,"TEACHER");ownsQuiz(u,id);
    Integer count=db.queryForObject("SELECT COUNT(*) FROM questions q WHERE q.quiz_id=? AND (SELECT COUNT(*) FROM options o WHERE o.question_id=q.id)<2",Integer.class,id);
    Integer total=db.queryForObject("SELECT COUNT(*) FROM questions WHERE quiz_id=?",Integer.class,id);
    if(total==0||count>0)throw new IllegalStateException("أضف أسئلة تحتوي على اختيارين على الأقل قبل النشر.");
    db.update("UPDATE quizzes SET published=1 WHERE id=?",id);return Map.of("message","تم نشر الامتحان.");
  }

  @PostMapping("/quizzes/{id}/attempts") @Transactional public Map<String,Object> start(@RequestHeader(value="Authorization",required=false) String h,@PathVariable String id){
    var u=me(h);role(u,"STUDENT");Integer published=db.queryForObject("SELECT COUNT(*) FROM quizzes WHERE id=? AND published=1",Integer.class,id);
    if(published==null||published==0)throw new NoSuchElementException("الامتحان غير متاح.");
    var existing=db.query("SELECT id,status FROM exam_attempts WHERE exam_id=? AND student_id=?",(r,n)->new String[]{r.getString(1),r.getString(2)},id,u.id());
    if(!existing.isEmpty()){if(existing.get(0)[1].equals("IN_PROGRESS"))return attemptPayload(existing.get(0)[0],u);throw new IllegalStateException("سبق لك تسليم هذا الامتحان أو تم قفله.");}
    String aid=id();db.update("INSERT INTO exam_attempts(id,exam_id,student_id) VALUES(?,?,?)",aid,id,u.id());return attemptPayload(aid,u);
  }
  private Map<String,Object> attemptPayload(String aid,UserResponse u){
    var attempt=db.queryForMap("SELECT a.id,a.status,a.strikes,q.title,q.duration_minutes,MAX(0,CAST((julianday(datetime(a.started_at, '+' || q.duration_minutes || ' minutes'))-julianday('now'))*86400 AS INTEGER)) remaining_seconds FROM exam_attempts a JOIN quizzes q ON q.id=a.exam_id WHERE a.id=?",aid);
    List<Map<String,Object>> questions=db.query("SELECT id,body,points,sort_order FROM questions WHERE quiz_id=(SELECT exam_id FROM exam_attempts WHERE id=?) ORDER BY sort_order",(r,n)->map("id",r.getString(1),"body",r.getString(2),"points",r.getDouble(3),"options",db.query("SELECT id,body FROM options WHERE question_id=? ORDER BY sort_order",(o,k)->map("id",o.getString(1),"body",o.getString(2)),r.getString(1))),aid);
    Map<String,String> answers=new HashMap<>();db.query("SELECT question_id,option_id FROM answers WHERE attempt_id=?",r->{answers.put(r.getString(1),r.getString(2));},aid);
    return map("attempt",attempt,"questions",questions,"answers",answers);
  }
  private String attemptOwner(UserResponse u,String attemptId){var a=db.query("SELECT student_id,status FROM exam_attempts WHERE id=?",(r,n)->new String[]{r.getString(1),r.getString(2)},attemptId);if(a.isEmpty()||!a.get(0)[0].equals(u.id()))throw new SecurityException("المحاولة غير متاحة لحسابك.");if(!a.get(0)[1].equals("IN_PROGRESS"))throw new IllegalStateException("المحاولة مغلقة.");return a.get(0)[0];}
  @PutMapping("/attempts/{id}/answers/{questionId}") public Map<String,String> answer(@RequestHeader(value="Authorization",required=false) String h,@PathVariable String id,@PathVariable String questionId,@Valid @RequestBody AnswerRequest req){
    var u=me(h);role(u,"STUDENT");attemptOwner(u,id);
    Integer expired=db.queryForObject("SELECT CASE WHEN datetime(a.started_at,'+' || q.duration_minutes || ' minutes')<=CURRENT_TIMESTAMP THEN 1 ELSE 0 END FROM exam_attempts a JOIN quizzes q ON q.id=a.exam_id WHERE a.id=?",Integer.class,id);
    if(expired!=null && expired==1){
      Double finalScore=db.queryForObject("SELECT COALESCE(SUM(CASE WHEN o.is_correct=1 THEN q.points ELSE 0 END),0) FROM answers a JOIN options o ON o.id=a.option_id JOIN questions q ON q.id=a.question_id WHERE a.attempt_id=?",Double.class,id);
      db.update("UPDATE exam_attempts SET status='SUBMITTED',score=?,submitted_at=CURRENT_TIMESTAMP WHERE id=?",finalScore,id);
      throw new IllegalStateException("انتهى وقت الامتحان وتم إغلاق المحاولة.");
    }
    Integer valid=db.queryForObject("SELECT COUNT(*) FROM options o JOIN questions q ON q.id=o.question_id JOIN exam_attempts a ON a.exam_id=q.quiz_id WHERE a.id=? AND q.id=? AND o.id=?",Integer.class,id,questionId,req.optionId());
    if(valid==null||valid==0)throw new IllegalArgumentException("الاختيار لا يتبع هذا السؤال.");
    db.update("INSERT INTO answers(id,attempt_id,question_id,option_id) VALUES(?,?,?,?) ON CONFLICT(attempt_id,question_id) DO UPDATE SET option_id=excluded.option_id",id(),id,questionId,req.optionId());
    return Map.of("message","تم حفظ الإجابة.");
  }
  @PostMapping("/attempts/{id}/submit") @Transactional public Map<String,Object> submit(@RequestHeader(value="Authorization",required=false) String h,@PathVariable String id){
    var u=me(h);role(u,"STUDENT");attemptOwner(u,id);
    Double score=db.queryForObject("SELECT COALESCE(SUM(CASE WHEN o.is_correct=1 THEN q.points ELSE 0 END),0) FROM answers a JOIN options o ON o.id=a.option_id JOIN questions q ON q.id=a.question_id WHERE a.attempt_id=?",Double.class,id);
    Double total=db.queryForObject("SELECT COALESCE(SUM(q.points),0) FROM questions q JOIN exam_attempts a ON a.exam_id=q.quiz_id WHERE a.id=?",Double.class,id);
    db.update("UPDATE exam_attempts SET status='SUBMITTED',score=?,submitted_at=CURRENT_TIMESTAMP WHERE id=?",score,id);
    return map("score",score,"total",total,"percentage",total==0?0:Math.round(score/total*10000.0)/100.0,"status","SUBMITTED");
  }
  @GetMapping("/results") public List<Map<String,Object>> results(@RequestHeader(value="Authorization",required=false) String h){
    var u=me(h);
    if(u.role().equals("STUDENT"))return db.query("SELECT a.id,q.title,a.status,a.score,a.strikes,a.started_at,a.submitted_at FROM exam_attempts a JOIN quizzes q ON q.id=a.exam_id WHERE a.student_id=? ORDER BY a.started_at DESC",(r,n)->map("id",r.getString(1),"title",r.getString(2),"status",r.getString(3),"score",r.getObject(4),"strikes",r.getInt(5),"startedAt",r.getString(6),"submittedAt",r.getString(7)),u.id());
    if(u.role().equals("TEACHER"))return db.query("SELECT a.id,q.title,u.full_name student,a.status,a.score,a.strikes,a.started_at,a.submitted_at FROM exam_attempts a JOIN quizzes q ON q.id=a.exam_id JOIN subjects s ON s.id=q.subject_id JOIN users u ON u.id=a.student_id WHERE s.teacher_id=? ORDER BY a.started_at DESC",(r,n)->map("id",r.getString(1),"title",r.getString(2),"student",r.getString(3),"status",r.getString(4),"score",r.getObject(5),"strikes",r.getInt(6),"startedAt",r.getString(7),"submittedAt",r.getString(8)),u.id());
    return db.query("SELECT a.id,q.title,u.full_name student,a.status,a.score,a.strikes,a.started_at,a.submitted_at FROM exam_attempts a JOIN quizzes q ON q.id=a.exam_id JOIN users u ON u.id=a.student_id ORDER BY a.started_at DESC",(r,n)->map("id",r.getString(1),"title",r.getString(2),"student",r.getString(3),"status",r.getString(4),"score",r.getObject(5),"strikes",r.getInt(6),"startedAt",r.getString(7),"submittedAt",r.getString(8)));
  }
  @PostMapping("/attempts/{id}/integrity-events") public Map<String,Object> integrity(@RequestHeader(value="Authorization",required=false) String h,@PathVariable String id,@RequestBody Map<String,String> body){
    var u=me(h);role(u,"STUDENT");attemptOwner(u,id);String type=body.get("eventType");
    if(!Set.of("TAB_HIDDEN","FULLSCREEN_EXIT","WINDOW_BLUR").contains(type))throw new IllegalArgumentException("نوع المخالفة غير معروف.");
    Integer strikes=db.queryForObject("SELECT strikes FROM exam_attempts WHERE id=?",Integer.class,id)+1;
    String status=strikes>=3?"LOCKED":"IN_PROGRESS";db.update("UPDATE exam_attempts SET strikes=?,status=? WHERE id=?",strikes,status,id);
    db.update("INSERT INTO integrity_events(id,attempt_id,event_type,strike_number) VALUES(?,?,?,?)",id(),id,type,strikes);
    return map("strikes",strikes,"status",status,"locked",status.equals("LOCKED"));
  }
}