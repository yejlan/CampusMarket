package edu.campus.market.service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import edu.campus.market.entity.Entities.*;
import edu.campus.market.mapper.*;
import edu.campus.market.web.Inputs.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.market.web.Problem.*;
import static edu.campus.market.web.Api.fields;
@Service
public class AdminService {
    private final MemberMapper members;
    private final ProductMapper products;
    private final OrderMapper orders;
    private final BlockMapper blocks;
    private final BannerMapper banners;
    private final FeeMapper fees;
    private final AuthService auth;
    private final TradeService trade;
    private final CatalogService catalog;
    private final Pictures pictures;
    public AdminService(MemberMapper members,ProductMapper products,OrderMapper orders,BlockMapper blocks,BannerMapper banners,FeeMapper fees,AuthService auth,TradeService trade,CatalogService catalog,Pictures pictures){
        this.members=members;this.products=products;this.orders=orders;this.blocks=blocks;this.banners=banners;this.fees=fees;this.auth=auth;this.trade=trade;this.catalog=catalog;this.pictures=pictures;
    }
    public List<?> members(String status){
        var query=new QueryWrapper<Member>().ne("role","ADMIN").orderByDesc("id");if(!status.isBlank())query.eq("status",status);
        return members.selectList(query).stream().map(m->fields("profile",auth.profile(m),"status",m.status,"documents",m.licenseKey!=null)).toList();
    }
    private Member target(long id){var person=found(members.selectById(id));require(!"ADMIN".equals(person.role),403,"不能修改管理员");return person;}
    private Member seller(long id){var person=target(id);require("MERCHANT".equals(person.role),400,"目标不是商家");return person;}
    public String document(long id,String kind){var person=seller(id);require(Set.of("license","identity").contains(kind),404,"材料不存在");return found("license".equals(kind)?person.licenseKey:person.identityKey);}
    @Transactional public void audit(long id,boolean approved){trade.lock();var person=target(id);require("PENDING".equals(person.status),409,"仅可审核待审账号");person.status=approved?"ACTIVE":"REJECTED";members.updateById(person);}
    @Transactional public void edit(long id,Profile input){
        trade.lock();var person=target(id);require(!"DELETED".equals(person.status),409,"账号已删除");
        person.name=input.name();person.phone=input.phone();person.email=input.email();person.city=input.city();person.gender=input.gender();if(input.bankAccount()!=null)person.bankAccount=input.bankAccount();members.updateById(person);
    }
    @Transactional public void remove(long id){
        trade.lock();var person=target(id);require(orders.selectCount(new QueryWrapper<Order>().and(q->q.eq("buyer_id",id).or().eq("merchant_id",id)).in("status","PAID","SHIPPED","RETURN_REQUESTED","RETURN_APPROVED","RETURN_SHIPPED"))==0,409,"有未完结订单，不能删除");
        require(orders.selectCount(new QueryWrapper<Order>().and(q->q.eq("buyer_id",id).or().eq("merchant_id",id)).eq("status","COMPLETED").gt("completed_at",trade.now().minusHours(24)))==0,409,"仍处于退货申请期限");
        person.status="DELETED";members.updateById(person);if("MERCHANT".equals(person.role))offlineAll(id);
    }
    public List<Fee> fees(){return fees.selectList(new QueryWrapper<Fee>().orderByAsc("id"));}
    public Object metrics(long id){
        seller(id);var finals=orders.selectList(new QueryWrapper<Order>().eq("merchant_id",id).in("status","COMPLETED","RETURN_REJECTED","RETURN_REQUESTED","RETURN_APPROVED","RETURN_SHIPPED"));
        return fields("gross",finals.stream().mapToLong(o->o.gross).sum(),"orders",finals.size(),"service",catalog.score(id,"PRODUCT",true));
    }
    @Transactional public void level(long id,int level){trade.lock();var person=seller(id);found(fees.selectById(level));person.merchantLevel=level;members.updateById(person);}
    @Transactional public void ban(long id,int hours){trade.lock();var person=seller(id);person.bannedUntil=trade.now().plusHours(hours);members.updateById(person);}
    @Transactional public void expireBans(){trade.lock();members.update(null,new UpdateWrapper<Member>().le("banned_until",trade.now()).set("banned_until",null));}
    private void offlineAll(long id){products.update(null,new UpdateWrapper<Product>().eq("merchant_id",id).ne("status","OFFLINE").set("status","OFFLINE"));}
    @Transactional public void close(long id,boolean closed){trade.lock();var person=seller(id);person.shopClosed=closed;members.updateById(person);if(closed)offlineAll(id);}
    public List<?> blocked(long owner){return blocks.selectList(new QueryWrapper<Block>().eq("owner_id",owner).orderByDesc("id")).stream().map(b->fields("buyerId",b.buyerId,"reason",b.reason,"name",found(members.selectById(b.buyerId)).name)).toList();}
    @Transactional public void block(long owner,long id,String reason){
        trade.lock();var person=target(id);require("BUYER".equals(person.role),400,"只可拉黑买家");
        var record=blocks.selectOne(new QueryWrapper<Block>().eq("owner_id",owner).eq("buyer_id",id));
        if(record==null){record=new Block();record.ownerId=owner;record.buyerId=id;record.reason=reason;blocks.insert(record);}else{record.reason=reason;blocks.updateById(record);}
    }
    @Transactional public void unblock(long owner,long id){trade.lock();blocks.delete(new QueryWrapper<Block>().eq("owner_id",owner).eq("buyer_id",id));}
    public List<Banner> banners(boolean all){
        var query=new QueryWrapper<Banner>().orderByAsc("sort_order","id");if(!all)query.eq("enabled",true);
        return banners.selectList(query).stream().filter(b->all||visible(b)).toList();
    }
    private boolean visible(Banner b){
        var item=b.productId==null?null:products.selectById(b.productId);
        if(item!=null&&!"PUBLISHED".equals(item.status))return false;
        var shop=item!=null?item.merchantId:b.merchantId;if(shop==null)return true;
        var person=members.selectById(shop);return person!=null&&"ACTIVE".equals(person.status)&&!person.shopClosed;
    }
    @Transactional public long banner(long actor,Long id,BannerInput in){
        trade.lock();pictures.owned(actor,in.imagePath());require(in.productId()==null||in.merchantId()==null,400,"商品与店铺只选一个链接目标");
        if(in.productId()!=null)found(products.selectById(in.productId()));if(in.merchantId()!=null)seller(in.merchantId());
        var b=id==null?new Banner():found(banners.selectById(id));b.title=in.title();b.imagePath=in.imagePath();b.productId=in.productId();b.merchantId=in.merchantId();b.sortOrder=in.sortOrder();b.enabled=in.enabled();
        if(id==null)banners.insert(b);else banners.update(null,new UpdateWrapper<Banner>().eq("id",id).set("title",b.title).set("image_path",b.imagePath).set("product_id",b.productId).set("merchant_id",b.merchantId).set("sort_order",b.sortOrder).set("enabled",b.enabled));return b.id;
    }
    @Transactional public void deleteBanner(long id){trade.lock();found(banners.selectById(id));banners.deleteById(id);}
}
