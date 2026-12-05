package edu.campus.market.web;
import edu.campus.market.entity.Entities.Member;
import edu.campus.market.service.AuthService;
import java.util.Arrays;
import javax.servlet.http.HttpServletRequest;
import org.aspectj.lang.*;
import org.aspectj.lang.annotation.*;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.*;
@Aspect
@Component
public class AccessAspect {
    private final AuthService auth;
    public AccessAspect(AuthService auth){this.auth=auth;}
    // AOP checks login and role before a protected MVC controller is invoked.
    @Around("@annotation(access)") public Object check(ProceedingJoinPoint call,Access access) throws Throwable {
        var request=request();Member person=auth.authenticate(request.getHeader("Authorization"));
        Problem.require(access.value().length==0||Arrays.asList(access.value()).contains(person.role),403,"没有此操作权限");
        request.setAttribute("actor",person);return call.proceed();
    }
    public static HttpServletRequest request(){return ((ServletRequestAttributes)RequestContextHolder.currentRequestAttributes()).getRequest();}
    public static Member actor(){return (Member)request().getAttribute("actor");}
}
