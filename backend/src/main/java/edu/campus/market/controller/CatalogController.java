package edu.campus.market.controller;
import edu.campus.market.service.*;
import edu.campus.market.web.*;
import edu.campus.market.web.Inputs.*;
import javax.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import static edu.campus.market.web.AccessAspect.actor;
@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalog;
    private final AdminService admin;
    public CatalogController(CatalogService catalog,AdminService admin){this.catalog=catalog;this.admin=admin;}
    @GetMapping("/products") public Api<?> search(@RequestParam(required=false) Long shop,@RequestParam(required=false) String term,@RequestParam(defaultValue="recent") String sort,@RequestParam(defaultValue="1") int page){return Api.ok(catalog.search(shop,term,sort,page));}
    @GetMapping("/products/{id}") public Api<?> product(@PathVariable long id){return Api.ok(catalog.detail(id));}
    @GetMapping("/shops/{id}") public Api<?> shop(@PathVariable long id){return Api.ok(catalog.shop(id));}
    @GetMapping("/banners") public Api<?> banners(){return Api.ok(admin.banners(false));}
    @Access({"MERCHANT","ADMIN"}) @GetMapping("/buyers/{id}/rating") public Api<?> rating(@PathVariable long id){return Api.ok(catalog.buyerRating(id));}
    @Access("MERCHANT") @GetMapping("/merchant/products") public Api<?> own(@RequestParam(defaultValue="") String status){return Api.ok(catalog.own(actor().id,status));}
    @Access("MERCHANT") @PostMapping("/merchant/products") public ResponseEntity<?> draft(@Valid @RequestBody ProductInput in){return Api.created(Api.fields("id",catalog.create(actor().id,in)));}
    @Access("MERCHANT") @PutMapping("/merchant/products/{id}/submission") public Api<?> submit(@PathVariable long id){catalog.submit(id,actor().id);return Api.ok(null);}
    @Access("MERCHANT") @PutMapping("/merchant/products/{id}/delisting") public Api<?> offline(@PathVariable long id){catalog.offline(id,actor().id);return Api.ok(null);}
}
