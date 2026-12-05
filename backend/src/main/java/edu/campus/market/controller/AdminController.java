package edu.campus.market.controller;
import edu.campus.market.service.*;
import edu.campus.market.web.*;
import edu.campus.market.web.Inputs.*;
import javax.validation.Valid;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import static edu.campus.market.web.AccessAspect.actor;
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;
    private final CatalogService catalog;
    private final TradeService trade;
    private final Pictures pictures;
    public AdminController(AdminService admin,CatalogService catalog,TradeService trade,Pictures pictures){this.admin=admin;this.catalog=catalog;this.trade=trade;this.pictures=pictures;}
    @Access("ADMIN") @GetMapping("/members") public Api<?> members(@RequestParam(defaultValue="") String status){return Api.ok(admin.members(status));}
    @Access("ADMIN") @PutMapping("/members/{id}/approval") public Api<?> audit(@PathVariable long id,@Valid @RequestBody Flag in){admin.audit(id,in.approved());return Api.ok(null);}
    @Access("ADMIN") @PutMapping("/members/{id}") public Api<?> edit(@PathVariable long id,@Valid @RequestBody Profile in){admin.edit(id,in);return Api.ok(null);}
    @Access("ADMIN") @DeleteMapping("/members/{id}") public Api<?> delete(@PathVariable long id){admin.remove(id);return Api.ok(null);}
    @Access("ADMIN") @GetMapping("/members/{id}/documents/{kind}") public ResponseEntity<Resource> document(@PathVariable long id,@PathVariable String kind){return AuthController.jpeg(new FileSystemResource(pictures.read(admin.document(id,kind),true)),true);}
    @Access("ADMIN") @GetMapping("/products") public Api<?> products(){return Api.ok(catalog.pending());}
    @Access("ADMIN") @PutMapping("/products/{id}/approval") public Api<?> productAudit(@PathVariable long id,@Valid @RequestBody Flag in){catalog.audit(id,in.approved());return Api.ok(null);}
    @Access("ADMIN") @PostMapping("/members/{id}/recharges") public ResponseEntity<?> recharge(@PathVariable long id,@Valid @RequestBody Recharge in){return Api.created(Api.fields("balance",trade.recharge(id,in.cents())));}
    @Access("ADMIN") @GetMapping("/fees") public Api<?> fees(){return Api.ok(admin.fees());}
    @Access("ADMIN") @GetMapping("/account") public Api<?> account(){return Api.ok(trade.account());}
    @Access("ADMIN") @GetMapping("/merchants/{id}/metrics") public Api<?> metrics(@PathVariable long id){return Api.ok(admin.metrics(id));}
    @Access("ADMIN") @PutMapping("/merchants/{id}/level") public Api<?> level(@PathVariable long id,@Valid @RequestBody Level in){admin.level(id,in.level());return Api.ok(null);}
    @Access("ADMIN") @PutMapping("/merchants/{id}/ban") public Api<?> ban(@PathVariable long id,@Valid @RequestBody Ban in){admin.ban(id,in.hours());return Api.ok(null);}
    @Access("ADMIN") @PutMapping("/merchants/{id}/closure") public Api<?> close(@PathVariable long id,@Valid @RequestBody Switch in){admin.close(id,in.enabled());return Api.ok(null);}
    @Access("ADMIN") @GetMapping("/banners") public Api<?> banners(){return Api.ok(admin.banners(true));}
    @Access("ADMIN") @PostMapping("/banners") public ResponseEntity<?> banner(@Valid @RequestBody BannerInput in){return Api.created(Api.fields("id",admin.banner(actor().id,null,in)));}
    @Access("ADMIN") @PutMapping("/banners/{id}") public Api<?> bannerUpdate(@PathVariable long id,@Valid @RequestBody BannerInput in){admin.banner(actor().id,id,in);return Api.ok(null);}
    @Access("ADMIN") @DeleteMapping("/banners/{id}") public Api<?> bannerDelete(@PathVariable long id){admin.deleteBanner(id);return Api.ok(null);}
}
