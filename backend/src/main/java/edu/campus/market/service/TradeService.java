package edu.campus.market.service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.market.entity.Entities.*;
import edu.campus.market.mapper.*;
import edu.campus.market.web.Inputs.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.market.web.Problem.*;
import static edu.campus.market.web.Api.fields;
@Service
public class TradeService {
    private final AccountMapper accounts;
    private final MemberMapper members;
    private final ProductMapper products;
    private final CartMapper carts;
    private final OrderMapper orders;
    private final FeeMapper fees;
    private final BlockMapper blocks;
    private final LedgerMapper ledger;
    private final Clock clock;
    public TradeService(AccountMapper accounts,MemberMapper members,ProductMapper products,CartMapper carts,OrderMapper orders,FeeMapper fees,BlockMapper blocks,LedgerMapper ledger,Clock clock){
        this.accounts=accounts;this.members=members;this.products=products;this.carts=carts;this.orders=orders;this.fees=fees;this.blocks=blocks;this.ledger=ledger;this.clock=clock;
    }
    LocalDateTime now(){return LocalDateTime.now(clock);}
    // Single MySQL row lock serializes mutations in this small lab system; all writers lock it before reading business state.
    Account lock(){return found(accounts.lock());}
    Member active(long id){var person=found(members.selectById(id));require("ACTIVE".equals(person.status),403,"账号不可用");return person;}
    private QueryWrapper<Cart> cartQuery(long buyer){return new QueryWrapper<Cart>().eq("buyer_id",buyer);}
    private Product purchasable(long buyer,long product,int quantity){
        var item=found(products.selectById(product));var seller=active(item.merchantId);
        require(!seller.shopClosed&&"PUBLISHED".equals(item.status)&&item.stock>=quantity,409,"商品已下架、店铺关闭或库存不足："+item.name);
        require(blocks.selectCount(new QueryWrapper<Block>().eq("buyer_id",buyer).in("owner_id",0L,item.merchantId))==0,403,"平台或该店铺限制此账号购买");return item;
    }
    public List<?> cart(long buyer){return carts.selectList(cartQuery(buyer).orderByAsc("id")).stream().map(row->fields("product",products.selectById(row.productId),"quantity",row.quantity)).toList();}
    @Transactional public void cartPut(long buyer,long product,int count){
        lock();active(buyer);purchasable(buyer,product,count);var row=carts.selectOne(cartQuery(buyer).eq("product_id",product));
        if(row==null){row=new Cart();row.buyerId=buyer;row.productId=product;row.quantity=count;carts.insert(row);}
        else{row.quantity=count;carts.updateById(row);}
    }
    @Transactional public void cartRemove(long buyer,long product){lock();carts.delete(cartQuery(buyer).eq("product_id",product));}
    public List<Order> list(Member actor,String filter){
        var query=new QueryWrapper<Order>().eq("BUYER".equals(actor.role)?"buyer_id":"merchant_id",actor.id).orderByDesc("id");
        if("returns".equals(filter))query.in("status","RETURN_REQUESTED","RETURN_APPROVED","RETURN_SHIPPED","RETURNED");
        return orders.selectList(query);
    }
    static long fee(long gross,int basisPoints){return (gross*basisPoints+5000)/10000;}
    static long pointsFor(long cash){return cash/100;}
    private void log(Long member,Long order,String kind,long cash,long points,long escrow,long fee){
        Ledger line=new Ledger();line.memberId=member;line.orderId=order;line.kind=kind;line.cashDelta=cash;line.pointsDelta=points;line.escrowDelta=escrow;line.feeDelta=fee;line.createdAt=now();ledger.insert(line);
    }
    public List<Ledger> ledger(long id){return ledger.selectList(new QueryWrapper<Ledger>().eq("member_id",id).orderByDesc("id").last("LIMIT 100"));}
    public Account account(){return accounts.selectById(1);}
    @Transactional public long recharge(long id,long cents){
        lock();var person=active(id);require(!"ADMIN".equals(person.role),400,"不能为管理员充值");person.balance=Math.addExact(person.balance,cents);members.updateById(person);log(id,null,"RECHARGE",cents,0,0,0);return person.balance;
    }
    @Transactional public List<Order> checkout(long id,long points,List<Long> productIds){
        require(productIds!=null&&!productIds.isEmpty(),400,"请选择要结算的商品");
        require(new HashSet<>(productIds).size()==productIds.size(),400,"结算商品不能重复");
        var account=lock();var buyer=active(id);var items=carts.selectList(cartQuery(id).in("product_id",productIds).orderByAsc("product_id"));
        require(items.size()==productIds.size(),409,"所选商品已不在购物车，请刷新后重试");
        require(points%100==0&&points<=buyer.points,400,"积分必须为 100 的倍数且不能超过余额");
        Map<Long,Product> available=new LinkedHashMap<>();long maxPoints=0;
        for(var row:items){var product=purchasable(id,row.productId,row.quantity);available.put(product.id,product);maxPoints+=(product.price*row.quantity/100)*100;}
        require(points<=maxPoints,400,"抵扣超过订单可抵扣金额");
        var batch=UUID.randomUUID().toString();var result=new ArrayList<Order>();long remaining=points;
        // Wallet, order rows, inventory, escrow and journal entries commit or roll back together.
        for(var row:items){
            var product=available.get(row.productId);var seller=active(product.merchantId);var order=new Order();
            order.batchId=batch;order.buyerId=id;order.merchantId=seller.id;order.productId=product.id;order.productName=product.name;order.quantity=row.quantity;
            order.gross=product.price*row.quantity;order.spentPoints=Math.min(remaining,(order.gross/100)*100);remaining-=order.spentPoints;
            order.cash=order.gross-order.spentPoints;order.earnedPoints=pointsFor(order.cash);order.pointsReleased=false;
            order.feeBps=found(fees.selectById(seller.merchantLevel)).basisPoints;order.fee=fee(order.gross,order.feeBps);order.status="PAID";order.createdAt=now();
            require(buyer.balance>=order.cash,409,"钱包余额不足，整批订单未创建");
            buyer.balance-=order.cash;buyer.points-=order.spentPoints;account.escrow+=order.gross;
            product.stock-=row.quantity;if(product.stock==0)product.status="LOCKED";
            products.updateById(product);orders.insert(order);log(id,order.id,"ESCROW",-order.cash,-order.spentPoints,order.gross,0);result.add(order);
        }
        accounts.updateById(account);members.updateById(buyer);carts.delete(cartQuery(id).in("product_id",productIds));return result;
    }
    Order owned(long id,Member actor,boolean buyer){var order=found(orders.selectById(id));require(actor.id.equals(buyer?order.buyerId:order.merchantId),403,"不能操作他人订单");return order;}
    @Transactional public void ship(long id,Member actor,String reference){
        lock();active(actor.id);var order=owned(id,actor,false);require("PAID".equals(order.status),409,"订单不可发货");
        order.status="SHIPPED";order.shippingRef=reference;order.shippedAt=now();orders.updateById(order);
    }
    @Transactional public void receive(long id,Member actor){
        var account=lock();var order=actor==null?found(orders.selectById(id)):owned(id,actor,true);
        if(actor==null&&(!"SHIPPED".equals(order.status)||order.shippedAt.plusDays(7).isAfter(now())))return;
        require("SHIPPED".equals(order.status),409,"订单未发货或已经收货");
        var seller=found(members.selectById(order.merchantId));var product=found(products.selectById(order.productId));long net=order.gross-order.fee;
        seller.balance+=net;account.escrow-=order.gross;account.fees+=order.fee;product.sales+=order.quantity;
        if("LOCKED".equals(product.status)&&orders.selectCount(new QueryWrapper<Order>().eq("product_id",product.id).in("status","PAID","SHIPPED"))==1)product.status="COMPLETED";
        order.status="COMPLETED";order.completedAt=now();
        orders.updateById(order);members.updateById(seller);products.updateById(product);accounts.updateById(account);
        log(seller.id,id,"SETTLEMENT",net,0,-order.gross,order.fee);
    }
    @Transactional public void returnRequest(long id,Member actor,String reason){
        lock();var order=owned(id,actor,true);
        require("COMPLETED".equals(order.status)&&order.returnReason==null&&now().isBefore(order.completedAt.plusHours(24)),409,"仅可在收货后 24 小时内申请一次退货");
        order.status="RETURN_REQUESTED";order.returnReason=reason;orders.updateById(order);
    }
    @Transactional public void returnDecision(long id,Member actor,boolean approved){
        lock();var order=owned(id,actor,false);require("RETURN_REQUESTED".equals(order.status),409,"没有待审核退货");
        order.status=approved?"RETURN_APPROVED":"RETURN_REJECTED";orders.updateById(order);
    }
    @Transactional public void returnShip(long id,Member actor,String reference){
        lock();var order=owned(id,actor,true);require("RETURN_APPROVED".equals(order.status),409,"退货未获批准");
        order.status="RETURN_SHIPPED";order.returnRef=reference;orders.updateById(order);
    }
    @Transactional public void refund(long id,Member actor){
        var account=lock();var order=owned(id,actor,false);require("RETURN_SHIPPED".equals(order.status),409,"退货未寄出或已退款");
        var seller=found(members.selectById(order.merchantId));var buyer=found(members.selectById(order.buyerId));var product=found(products.selectById(order.productId));
        long net=order.gross-order.fee;seller.balance-=net;buyer.balance+=order.cash;buyer.points+=order.spentPoints;account.fees-=order.fee;
        product.stock+=order.quantity;product.sales-=order.quantity;
        if(seller.shopClosed||!"ACTIVE".equals(seller.status))product.status="OFFLINE";
        else if(Set.of("LOCKED","COMPLETED").contains(product.status))product.status="RETURNED";
        order.status="RETURNED";order.pointsReleased=true;orders.updateById(order);members.updateById(seller);members.updateById(buyer);products.updateById(product);accounts.updateById(account);
        log(seller.id,id,"RETURN_REVERSAL",-net,0,0,-order.fee);log(buyer.id,id,"REFUND",order.cash,order.spentPoints,0,0);
    }
    @Transactional public void releasePoints(long id){
        lock();var order=found(orders.selectById(id));
        if(order.pointsReleased||!Set.of("COMPLETED","RETURN_REJECTED").contains(order.status)||order.completedAt.plusHours(24).isAfter(now()))return;
        var buyer=found(members.selectById(order.buyerId));buyer.points+=order.earnedPoints;order.pointsReleased=true;members.updateById(buyer);orders.updateById(order);
        log(buyer.id,id,"REWARD",0,order.earnedPoints,0,0);
    }
    List<Long> dueReceipts(){return orders.selectList(new QueryWrapper<Order>().select("id").eq("status","SHIPPED").le("shipped_at",now().minusDays(7)).orderByAsc("id").last("LIMIT 100")).stream().map(o->o.id).toList();}
    List<Long> duePoints(){return orders.selectList(new QueryWrapper<Order>().select("id").in("status","COMPLETED","RETURN_REJECTED").eq("points_released",false).le("completed_at",now().minusHours(24)).orderByAsc("id").last("LIMIT 100")).stream().map(o->o.id).toList();}
}
