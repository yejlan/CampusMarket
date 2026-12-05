package edu.campus.market.service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.market.entity.Entities.*;
import edu.campus.market.mapper.*;
import edu.campus.market.web.Inputs.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static edu.campus.market.web.Problem.*;
import static edu.campus.market.web.Api.fields;
@Service
public class CatalogService {
    private final TradeService trade;
    private final MemberMapper members;
    private final ProductMapper products;
    private final ReviewMapper reviews;
    private final Pictures pictures;
    public CatalogService(TradeService trade,MemberMapper members,ProductMapper products,ReviewMapper reviews,Pictures pictures){this.trade=trade;this.members=members;this.products=products;this.reviews=reviews;this.pictures=pictures;}
    public Object search(Long shop,String term,String sort,int page){
        require(page>=1&&page<=10000,400,"页码无效");require(term==null||term.length()<=100,400,"关键词过长");
        return products.search(shop,term,sort,(page-1)*24).stream().map(row->fields("id",row.get("id"),"merchantId",row.get("merchant_id"),"merchantName",row.get("merchantName"),"name",row.get("name"),"category",row.get("category"),"price",row.get("price"),"originalPrice",row.get("original_price"),"conditionGrade",row.get("condition_grade"),"stock",row.get("stock"),"sales",row.get("sales"),"images",row.get("images"),"goodRate",row.get("goodRate"),"reviewCount",row.get("reviewCount"))).toList();
    }
    public Object shop(long id){var person=found(members.selectById(id));require("MERCHANT".equals(person.role)&&"ACTIVE".equals(person.status),404,"店铺不存在");return fields("id",id,"name",person.name,"level",person.merchantLevel,"closed",person.shopClosed,"service",score(id,"PRODUCT",true));}
    public Object detail(long id){
        Product item=found(products.selectById(id));var seller=found(members.selectById(item.merchantId));
        require(!seller.shopClosed&&"ACTIVE".equals(seller.status)&&Set.of("PUBLISHED","LOCKED","COMPLETED","RETURNED").contains(item.status),404,"商品未公开");
        var entries=reviews.selectList(new QueryWrapper<Review>().eq("product_id",id).eq("kind","PRODUCT").orderByDesc("id"));
        return fields("product",item,"merchantName",seller.name,"reviews",entries.stream().map(row->fields("stars",row.stars,"serviceStars",row.serviceStars,"content",row.content,"createdAt",row.createdAt)).toList());
    }
    public List<Product> own(long id,String status){var query=new QueryWrapper<Product>().eq("merchant_id",id).orderByDesc("id");
        if("SOLD".equals(status))query.gt("sales",0);else if(!status.isBlank())query.eq("status",status);return products.selectList(query);}
    public List<Product> pending(){return products.selectList(new QueryWrapper<Product>().eq("status","PENDING").orderByAsc("id"));}
    private Product ownItem(long id,long merchant){var item=found(products.selectById(id));require(item.merchantId==merchant,403,"不能操作他人的商品");return item;}
    private Member canPublish(long merchant){var seller=trade.active(merchant);require(!seller.shopClosed&&(seller.bannedUntil==null||!seller.bannedUntil.isAfter(trade.now())),403,"店铺关闭或处于发布封禁期");return seller;}
    @Transactional public long create(long merchant,ProductInput input){
        trade.lock();canPublish(merchant);require(input.price()<=input.originalPrice(),400,"折扣价不能高于原价");
        input.images().forEach(pic->pictures.owned(merchant,pic));
        Product item=new Product();item.merchantId=merchant;item.name=input.name();item.category=input.category();item.price=input.price();item.originalPrice=input.originalPrice();
        item.dimensions=input.dimensions();item.instructions=input.instructions();item.negotiable=input.negotiable();item.conditionGrade=input.conditionGrade();item.stock=input.stock();item.sales=0;
        item.images=String.join(",",input.images());item.status="DRAFT";item.createdAt=trade.now();products.insert(item);return item.id;
    }
    @Transactional public void submit(long id,long merchant){
        trade.lock();canPublish(merchant);var item=ownItem(id,merchant);require(item.stock>0&&Set.of("DRAFT","OFFLINE","REJECTED","RETURNED").contains(item.status),409,"当前状态或库存不允许送审");item.status="PENDING";products.updateById(item);
    }
    @Transactional public void audit(long id,boolean approved){
        trade.lock();var item=found(products.selectById(id));require("PENDING".equals(item.status),409,"商品不在待审核状态");if(approved)canPublish(item.merchantId);
        item.status=approved?"PUBLISHED":"REJECTED";products.updateById(item);
    }
    @Transactional public void offline(long id,long merchant){trade.lock();var item=ownItem(id,merchant);item.status="OFFLINE";products.updateById(item);}
    @Transactional public void review(long orderId,Member actor,Rating input){
        trade.lock();boolean buyer="BUYER".equals(actor.role);var order=trade.owned(orderId,actor,buyer);
        require(!buyer||input.serviceStars()!=null,400,"请选择服务星级");
        require(buyer?Set.of("COMPLETED","RETURN_REJECTED","RETURNED").contains(order.status):Set.of("COMPLETED","RETURN_REQUESTED","RETURN_APPROVED","RETURN_SHIPPED","RETURN_REJECTED","RETURNED").contains(order.status),409,"订单状态不允许评价");
        Review row=new Review();row.orderId=orderId;row.productId=order.productId;row.authorId=actor.id;row.subjectId=buyer?order.merchantId:order.buyerId;
        boolean returnReview=!buyer&&(input.type()==null?order.status.startsWith("RETURN"):"RETURN".equals(input.type()));
        require(!returnReview||order.status.startsWith("RETURN"),409,"订单没有退货行为可供评价");
        row.kind=buyer?"PRODUCT":returnReview?"BUYER_RETURN":"BUYER";
        row.stars=input.stars();row.serviceStars=buyer?input.serviceStars():null;row.content=input.content();row.createdAt=trade.now();reviews.insert(row);
    }
    public Object buyerRating(long id){var person=found(members.selectById(id));require("BUYER".equals(person.role),404,"买家不存在");return fields("id",id,"name",person.name,"rating",score(id,"BUYER",false));}
    Object score(long subject,String kind,boolean service){
        var query=new QueryWrapper<Review>().eq("subject_id",subject);
        if(service)query.eq("kind",kind);else query.in("kind","BUYER","BUYER_RETURN");
        var rows=reviews.selectList(query);long positive=rows.stream().filter(r->(service?r.serviceStars:r.stars)>=4).count();
        return fields("count",rows.size(),"goodRate",rows.isEmpty()?null:Math.round(1000.0*positive/rows.size())/10.0);
    }
}
