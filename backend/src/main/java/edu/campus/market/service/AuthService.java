package edu.campus.market.service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.market.entity.Entities.*;
import edu.campus.market.mapper.*;
import edu.campus.market.web.Inputs.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import static edu.campus.market.web.Problem.*;
import static edu.campus.market.web.Api.fields;
@Service
public class AuthService {
    private final MemberMapper members;
    private final SessionMapper sessions;
    private final Captchas captchas;
    private final Pictures pictures;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final SecureRandom random=new SecureRandom();
    // Constructor injection makes business dependencies explicit and replaceable in tests.
    public AuthService(MemberMapper members,SessionMapper sessions,Captchas captchas,Pictures pictures,PasswordEncoder passwords,Clock clock){
        this.members=members;this.sessions=sessions;this.captchas=captchas;this.pictures=pictures;this.passwords=passwords;this.clock=clock;
    }
    @Bean ApplicationRunner initialAdmin(@Value("${market.admin-password}") String password){return args->{
        if(password.isBlank()||byLogin("admin")!=null)return;
        require(password.length()>=8&&validPassword(password),400,"管理员密码至少 8 字符且不超过 72 字节");
        Member admin=new Member();admin.loginId="admin";admin.passwordHash=passwords.encode(password);admin.role="ADMIN";admin.status="ACTIVE";
        admin.name="平台管理员";admin.phone="0000000";admin.gender="其他";members.insert(admin);
    };}
    private LocalDateTime now(){return LocalDateTime.now(clock);}
    private Member byLogin(String id){return members.selectOne(new QueryWrapper<Member>().eq("login_id",id));}
    private boolean validPassword(String value){return value.getBytes(StandardCharsets.UTF_8).length<=72;}
    public long register(Registration in,MultipartFile license,MultipartFile identity){
        captchas.verify(in.captchaId(),in.captchaCode());require(validPassword(in.password()),400,"密码不超过 72 个 UTF-8 字节");
        require(!"admin".equalsIgnoreCase(in.loginId())&&byLogin(in.loginId())==null,409,"账号已使用");
        Member person=new Member();person.loginId=in.loginId();person.passwordHash=passwords.encode(in.password());person.role=in.role();person.status="PENDING";
        person.name=in.name();person.phone=in.phone();person.email=in.email();person.city=in.city();person.gender=in.gender();person.bankAccount=in.bankAccount();
        if("BUYER".equals(in.role()))require(in.email()!=null&&!in.email().isBlank()&&in.city()!=null&&!in.city().isBlank(),400,"普通用户须填写邮箱和城市");
        try {
            if("MERCHANT".equals(in.role())){person.licenseKey=pictures.write(license,true);person.identityKey=pictures.write(identity,true);person.merchantLevel=1;}
            members.insert(person);return person.id;
        } catch(RuntimeException ex){pictures.delete(person.licenseKey,true);pictures.delete(person.identityKey,true);throw ex;}
    }
    private String digest(String token){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));}catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
    public Object login(Login in){
        var person=byLogin(in.loginId());require(person!=null&&validPassword(in.password())&&passwords.matches(in.password(),person.passwordHash),401,"账号或密码错误");
        require("ACTIVE".equals(person.status),403,"账号未通过审核或已停用");
        byte[] bytes=new byte[32];random.nextBytes(bytes);String token=HexFormat.of().formatHex(bytes);
        Session session=new Session();session.id=digest(token);session.memberId=person.id;session.expiresAt=now().plusHours(12);sessions.insert(session);
        return fields("token",token,"profile",profile(person));
    }
    public Member authenticate(String header){
        require(header!=null&&header.matches("Bearer [a-f0-9]{64}"),401,"请先登录");
        Session session=sessions.selectById(digest(header.substring(7)));require(session!=null&&session.expiresAt.isAfter(now()),401,"登录已失效");
        Member person=members.selectById(session.memberId);require(person!=null&&"ACTIVE".equals(person.status),403,"账号已停用");return person;
    }
    public void logout(String header){sessions.deleteById(digest(header.substring(7)));}
    public Object profile(Member p){return fields("id",p.id,"loginId",p.loginId,"name",p.name,"role",p.role,"email",p.email,"phone",p.phone,"city",p.city,"gender",p.gender,"bankTail",p.bankAccount==null?null:p.bankAccount.substring(12),"balance",p.balance,"points",p.points,"merchantLevel",p.merchantLevel,"shopClosed",p.shopClosed,"bannedUntil",p.bannedUntil);}
}
