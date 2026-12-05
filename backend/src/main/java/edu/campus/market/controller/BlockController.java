package edu.campus.market.controller;
import edu.campus.market.service.AdminService;
import edu.campus.market.web.*;
import edu.campus.market.web.Inputs.Text;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;
import static edu.campus.market.web.AccessAspect.actor;
@RestController
@RequestMapping("/api/blocks")
public class BlockController {
    private final AdminService admin;
    public BlockController(AdminService admin){this.admin=admin;}
    private long owner(){return "ADMIN".equals(actor().role)?0:actor().id;}
    @Access({"ADMIN","MERCHANT"}) @GetMapping public Api<?> list(){return Api.ok(admin.blocked(owner()));}
    @Access({"ADMIN","MERCHANT"}) @PutMapping("/{buyerId}") public Api<?> block(@PathVariable long buyerId,@Valid @RequestBody Text in){admin.block(owner(),buyerId,in.text());return Api.ok(null);}
    @Access({"ADMIN","MERCHANT"}) @DeleteMapping("/{buyerId}") public Api<?> remove(@PathVariable long buyerId){admin.unblock(owner(),buyerId);return Api.ok(null);}
}
