package edu.campus.market.controller;
import edu.campus.market.service.*;
import edu.campus.market.web.*;
import edu.campus.market.web.Inputs.*;
import javax.validation.Valid;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import static edu.campus.market.web.AccessAspect.*;
@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;
    private final Captchas captchas;
    private final Pictures pictures;
    private final TradeService trade;
    public AuthController(AuthService auth,Captchas captchas,Pictures pictures,TradeService trade){this.auth=auth;this.captchas=captchas;this.pictures=pictures;this.trade=trade;}
    @PostMapping("/captchas") public ResponseEntity<?> captcha(){return Api.created(captchas.create());}
    @PostMapping(value="/registrations",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public ResponseEntity<?> register(@Valid @RequestPart("registration") Registration in,@RequestPart(value="license",required=false) MultipartFile license,@RequestPart(value="identity",required=false) MultipartFile identity){return Api.created(Api.fields("id",auth.register(in,license,identity),"status","PENDING"));}
    @PostMapping("/sessions") public ResponseEntity<?> login(@Valid @RequestBody Login in){return Api.created(auth.login(in));}
    @Access @DeleteMapping("/sessions/current") public Api<?> logout(){auth.logout(request().getHeader("Authorization"));return Api.ok(null);}
    @Access @GetMapping("/me") public Api<?> me(){return Api.ok(auth.profile(actor()));}
    @Access @GetMapping("/me/ledger") public Api<?> ledger(){return Api.ok(trade.ledger(actor().id));}
    @Access({"ADMIN","MERCHANT"}) @PostMapping("/images") public ResponseEntity<?> upload(@RequestPart("image") MultipartFile image){return Api.created(Api.fields("path",pictures.publish(actor().id,image)));}
    @GetMapping("/images/{key}") public ResponseEntity<Resource> image(@PathVariable String key){return jpeg(new FileSystemResource(pictures.read(key,false)),false);}
    static ResponseEntity<Resource> jpeg(Resource resource,boolean privateFile){return ResponseEntity.ok().cacheControl(privateFile?CacheControl.noStore():CacheControl.maxAge(java.time.Duration.ofHours(1))).header("X-Content-Type-Options","nosniff").contentType(MediaType.IMAGE_JPEG).body(resource);}
}
