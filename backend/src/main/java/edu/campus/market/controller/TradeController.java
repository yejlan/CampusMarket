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
public class TradeController {
    private final TradeService trade;
    private final CatalogService catalog;
    public TradeController(TradeService trade,CatalogService catalog){this.trade=trade;this.catalog=catalog;}
    @Access("BUYER") @GetMapping("/cart/items") public Api<?> cart(){return Api.ok(trade.cart(actor().id));}
    @Access("BUYER") @PutMapping("/cart/items/{id}") public Api<?> add(@PathVariable long id,@Valid @RequestBody Quantity in){trade.cartPut(actor().id,id,in.quantity());return Api.ok(null);}
    @Access("BUYER") @DeleteMapping("/cart/items/{id}") public Api<?> remove(@PathVariable long id){trade.cartRemove(actor().id,id);return Api.ok(null);}
    @Access("BUYER") @PostMapping("/orders") public ResponseEntity<?> checkout(@Valid @RequestBody Checkout in){return Api.created(trade.checkout(actor().id,in.points(),in.productIds()));}
    @Access({"BUYER","MERCHANT"}) @GetMapping("/orders") public Api<?> orders(@RequestParam(defaultValue="") String filter){return Api.ok(trade.list(actor(),filter));}
    @Access("MERCHANT") @PutMapping("/orders/{id}/shipment") public Api<?> ship(@PathVariable long id,@Valid @RequestBody Shipping in){trade.ship(id,actor(),in.reference());return Api.ok(null);}
    @Access("BUYER") @PutMapping("/orders/{id}/receipt") public Api<?> receive(@PathVariable long id){trade.receive(id,actor());return Api.ok(null);}
    @Access("BUYER") @PostMapping("/orders/{id}/return") public ResponseEntity<?> request(@PathVariable long id,@Valid @RequestBody Text in){trade.returnRequest(id,actor(),in.text());return Api.created(null);}
    @Access("MERCHANT") @PutMapping("/orders/{id}/return/decision") public Api<?> decide(@PathVariable long id,@Valid @RequestBody Flag in){trade.returnDecision(id,actor(),in.approved());return Api.ok(null);}
    @Access("BUYER") @PutMapping("/orders/{id}/return/shipment") public Api<?> returnShip(@PathVariable long id,@Valid @RequestBody Shipping in){trade.returnShip(id,actor(),in.reference());return Api.ok(null);}
    @Access("MERCHANT") @PutMapping("/orders/{id}/return/receipt") public Api<?> refund(@PathVariable long id){trade.refund(id,actor());return Api.ok(null);}
    @Access({"BUYER","MERCHANT"}) @PostMapping("/orders/{id}/reviews") public ResponseEntity<?> review(@PathVariable long id,@Valid @RequestBody Rating in){catalog.review(id,actor(),in);return Api.created(null);}
}
