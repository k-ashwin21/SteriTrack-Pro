package com.healthtech.sterile;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@RestController @RequestMapping("/api")
public class ApiController {
 private final UserRepository users; private final InstrumentRepository instruments;
 private final ProcessEventRepository events; private final ReleaseDecisionRepository decisions;
 private final PasswordEncoder encoder;
 private final AuthenticationManager authenticationManager;
 private final SecurityContextRepository securityContextRepository;
 private static final List<String> STAGES=List.of("STERILIZATION","VERIFICATION","COOLING","STORAGE");
 public ApiController(UserRepository u,InstrumentRepository i,ProcessEventRepository e,ReleaseDecisionRepository d,PasswordEncoder p,AuthenticationManager am,SecurityContextRepository scr){
  users=u;instruments=i;events=e;decisions=d;encoder=p;
  authenticationManager=am;securityContextRepository=scr;
 }
 private User current(HttpSession s){ Object id=s.getAttribute("user"); if(id==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Please log in"); return users.findByUsername(id.toString()).orElseThrow(); }
 private void role(HttpSession s,String r){ if(!current(s).role.equals(r)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Access denied"); }
 @GetMapping("/auth/csrf")
 public Map<String,String> csrf(CsrfToken token) {
  return Map.of("token", token.getToken());
 }
 @PostMapping("/auth/register") public Map<String,Object> register(@RequestBody Map<String,String> b){
  String username=req(b,"username"), password=req(b,"password"), name=req(b,"fullName");
  if(password.length()<8) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must contain at least 8 characters");
  if(users.findByUsername(username).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Username already exists");
  users.save(new User(username,encoder.encode(password),"EMPLOYEE",name)); return Map.of("message","Employee account created");
 }
 @PostMapping("/auth/login")
 public Map<String,Object> login(
         @RequestBody Map<String,String> b,
         HttpSession s,
         HttpServletRequest request,
         HttpServletResponse response) {

  String username = req(b, "username");
  String password = req(b, "password");

  var authentication = authenticationManager.authenticate(
      new UsernamePasswordAuthenticationToken(username, password)
  );

  request.changeSessionId();

  SecurityContext context = SecurityContextHolder.createEmptyContext();
  context.setAuthentication(authentication);
  SecurityContextHolder.setContext(context);
  securityContextRepository.saveContext(context, request, response);

  User u = users.findByUsername(username).orElseThrow();
  s.setAttribute("user", u.username);

  return Map.of("username",u.username,"fullName",u.fullName,"role",u.role);
 } @PostMapping("/auth/logout") public Map<String,String> logout(HttpSession s){s.invalidate();return Map.of("message","Logged out");}
 @GetMapping("/auth/me") public Map<String,Object> me(HttpSession s){User u=current(s);return Map.of("username",u.username,"fullName",u.fullName,"role",u.role);}
 @PostMapping("/instruments") public Instrument createInstrument(@RequestBody Map<String,String> b,HttpSession s){
  role(s,"EMPLOYEE"); String qr=req(b,"qrCode");
  if(instruments.findByQrCode(qr).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"QR code already registered");
  Instrument x=new Instrument();x.id=UUID.randomUUID().toString();x.qrCode=qr;x.displayName=req(b,"displayName");
  x.itemType=req(b,"itemType").toUpperCase(); if(!List.of("TRAY","INSTRUMENT").contains(x.itemType)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Type must be TRAY or INSTRUMENT");
  x.parentTrayQr=b.getOrDefault("parentTrayQr",""); if(x.itemType.equals("INSTRUMENT")&&!x.parentTrayQr.isBlank()&&instruments.findByQrCode(x.parentTrayQr).filter(t->t.itemType.equals("TRAY")).isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Parent tray QR not found");
  return instruments.save(x);
 }
 @GetMapping("/instruments") public List<Instrument> all(HttpSession s){current(s);return instruments.findAllByOrderByCreatedAtDesc();}
 @GetMapping("/instruments/qr/{qr}") public Map<String,Object> byQr(@PathVariable String qr,HttpSession s){
  current(s); Instrument x=instruments.findByQrCode(qr).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"QR code not registered"));
  return detail(x);
 }
 @GetMapping("/instruments/{id}") public Map<String,Object> detailById(@PathVariable String id,HttpSession s){current(s);return detail(instruments.findById(id).orElseThrow());}
 private Map<String,Object> detail(Instrument x){
  List<ProcessEvent> history=events.findByInstrumentIdOrderByScannedAtAsc(x.id);
  Map<String,Boolean> completed=new LinkedHashMap<>(); for(String st:STAGES) completed.put(st,history.stream().anyMatch(e->e.stage.equals(st)&&e.outcome.equals("PASS")));
  boolean failed=STAGES.stream().anyMatch(st->{List<ProcessEvent> same=history.stream().filter(e->e.stage.equals(st)).toList();return !same.isEmpty()&&same.get(same.size()-1).outcome.equals("FAIL");});
  boolean all=completed.values().stream().allMatch(Boolean::booleanValue);
  return Map.of("instrument",x,"history",history,"stages",completed,"failed",failed,"allStagesPassed",all,"decisions",decisions.findByInstrumentIdOrderByDecidedAtDesc(x.id));
 }
 @PostMapping("/instruments/{id}/events") public Map<String,Object> addEvent(@PathVariable String id,@RequestBody Map<String,String> b,HttpSession s){
  User u=current(s); if(!u.role.equals("EMPLOYEE")) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Employee access required");
  Instrument x=instruments.findById(id).orElseThrow();
  String stage=req(b,"stage").toUpperCase(), outcome=req(b,"outcome").toUpperCase();
  if(!STAGES.contains(stage)||!List.of("PASS","FAIL").contains(outcome)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid stage or outcome");
  if(!x.releaseStatus.equals("NOT_SUBMITTED")&&!x.releaseStatus.equals("REJECTED")&&!x.releaseStatus.equals("BLOCKED")) throw new ResponseStatusException(HttpStatus.CONFLICT,"This record is awaiting checker decision or already released");
  List<ProcessEvent> prior=events.findByInstrumentIdOrderByScannedAtAsc(id);
  int index=STAGES.indexOf(stage);
  if(index>0 && prior.stream().noneMatch(e->e.stage.equals(STAGES.get(index-1))&&e.outcome.equals("PASS"))) throw new ResponseStatusException(HttpStatus.CONFLICT,"Complete the previous stage successfully first");
  if(prior.stream().anyMatch(e->e.stage.equals(stage)&&e.outcome.equals("PASS"))) throw new ResponseStatusException(HttpStatus.CONFLICT,"This stage has already passed. Ask checker to reject/reopen before reprocessing.");
  if(stage.equals("STERILIZATION")&&req(b,"cycleId").isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Cycle ID is required");
  if(stage.equals("STERILIZATION")&&req(b,"cycleDetails").isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Cycle details are required");
  if(stage.equals("VERIFICATION")&&req(b,"verificationResults").isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Verification results are required");
  ProcessEvent ev=new ProcessEvent();ev.instrumentId=id;ev.stage=stage;ev.outcome=outcome;ev.employeeUsername=u.username;ev.cycleId=b.getOrDefault("cycleId","");
  ev.cycleDetails=b.getOrDefault("cycleDetails","");ev.verificationResults=b.getOrDefault("verificationResults","");ev.evidenceNote=b.getOrDefault("evidenceNote","");
  events.save(ev); x.currentStatus=outcome.equals("FAIL")?"FAILED_"+stage:stage+"_COMPLETED";
  if(outcome.equals("FAIL")) x.releaseStatus="BLOCKED"; instruments.save(x);
  return detail(x);
 }
 @PostMapping("/instruments/{id}/urgent") public Instrument urgent(@PathVariable String id,@RequestBody Map<String,Boolean> b,HttpSession s){
  role(s,"EMPLOYEE");Instrument x=instruments.findById(id).orElseThrow();x.urgent=Boolean.TRUE.equals(b.get("urgent"));return instruments.save(x);
 }
 @GetMapping("/checker/dashboard") public Map<String,Object> dashboard(HttpSession s){
  role(s,"CHECKER");List<Instrument> all=instruments.findAllByOrderByCreatedAtDesc();
  long failed=all.stream().filter(x->x.currentStatus.startsWith("FAILED")||x.releaseStatus.equals("BLOCKED")).count();
  long pending=all.stream().filter(x->!x.releaseStatus.equals("RELEASED")&&!x.releaseStatus.equals("REJECTED")).count();
  long urgentCount=all.stream().filter(x->x.urgent).count();
  return Map.of("instruments",all,"total",all.size(),"failed",failed,"pending",pending,"urgent",urgentCount);
 }
 @PostMapping("/checker/{id}/decision") public Map<String,Object> decision(@PathVariable String id,@RequestBody Map<String,String> b,HttpSession s){
  User u=current(s);if(!u.role.equals("CHECKER"))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Checker access required");
  Instrument x=instruments.findById(id).orElseThrow();String d=req(b,"decision").toUpperCase(),reason=b.getOrDefault("reason","");
  if(!List.of("ACCEPT","REJECT","HOLD").contains(d))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Decision must be ACCEPT, REJECT or HOLD");
  List<ProcessEvent> h=events.findByInstrumentIdOrderByScannedAtAsc(id);
  boolean all=STAGES.stream().allMatch(st->h.stream().anyMatch(e->e.stage.equals(st)&&e.outcome.equals("PASS")));
  boolean failed=STAGES.stream().anyMatch(st->{List<ProcessEvent> same=h.stream().filter(e->e.stage.equals(st)).toList();return !same.isEmpty()&&same.get(same.size()-1).outcome.equals("FAIL");});
  if(d.equals("ACCEPT")&&(!all||failed))throw new ResponseStatusException(HttpStatus.CONFLICT,"Release blocked: all four stages must pass and no failed cycle may remain unresolved");
  if(reason.isBlank()&&!d.equals("ACCEPT"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A reason is required");
  ReleaseDecision rd=new ReleaseDecision();rd.instrumentId=id;rd.checkerUsername=u.username;rd.decision=d;rd.reason=reason;decisions.save(rd);
  x.releaseStatus=d.equals("ACCEPT")?"RELEASED":d.equals("REJECT")?"REJECTED":"BLOCKED";instruments.save(x);
  return detail(x);
 }
 private String req(Map<String,String>b,String k){String v=b.get(k);if(v==null||v.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,k+" is required");return v.trim();}
}


