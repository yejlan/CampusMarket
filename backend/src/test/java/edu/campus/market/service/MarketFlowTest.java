package edu.campus.market.service;
import com.fasterxml.jackson.databind.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.*;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"market.admin-password=MarketQa_2026!","market.sweep-ms=3600000"})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="MARKET_QA_DB_URL",matches=".+")
class MarketFlowTest {
    @TempDir static Path uploads;
    @DynamicPropertySource static void configuration(DynamicPropertyRegistry registry){
        registry.add("spring.datasource.url",()->System.getenv("MARKET_QA_DB_URL"));
        registry.add("market.uploads",()->uploads.toString());
    }
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired Captchas captchas;
    @Autowired JdbcTemplate sql;
    @Autowired Sweeper sweeper;
    private final String suffix=UUID.randomUUID().toString().substring(0,8);
    private final String password="MarketQa_2026!";
    private byte[] image() throws Exception {
        var bytes=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(20,20,BufferedImage.TYPE_INT_RGB),"png",bytes);return bytes.toByteArray();
    }
    private JsonNode response(ResultActions action,int status) throws Exception {
        var result=action.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().is(status)).andReturn();
        var body=json.readTree(result.getResponse().getContentAsByteArray());assertEquals(status<400,body.path("success").asBoolean());return body.path("data");
    }
    private JsonNode request(String method,String path,String token,Object body,int status) throws Exception {
        var request=org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method),"/api"+path);
        if(token!=null)request.header("Authorization","Bearer "+token);
        if(body!=null)request.contentType("application/json").content(json.writeValueAsBytes(body));
        return response(mvc.perform(request),status);
    }
    private JsonNode login(String id,int status) throws Exception {return request("POST","/sessions",null,Map.of("loginId",id,"password",password),status);}
    private long register(String id,String role,boolean correct) throws Exception {
        var challenge=request("POST","/captchas",null,null,201);
        assertTrue(challenge.path("image").asText().startsWith("data:image/png;base64,"));
        String key=challenge.path("id").asText();
        var answers=(Map<?,?>)ReflectionTestUtils.getField(captchas,"cache");
        String answer=(String)ReflectionTestUtils.getField(answers.get(key),"code");
        var input=Map.ofEntries(Map.entry("loginId",id),Map.entry("role",role),Map.entry("password",password),Map.entry("name",id),Map.entry("phone","13800000000"),Map.entry("email","qa@example.test"),Map.entry("city","Campus"),Map.entry("gender","其他"),Map.entry("bankAccount","0000000000000001"),Map.entry("captchaId",key),Map.entry("captchaCode",correct?answer:"invalid"));
        var multipart=multipart("/api/registrations").file(new MockMultipartFile("registration","data.json","application/json",json.writeValueAsBytes(input)));
        if(role.equals("MERCHANT"))multipart.file(new MockMultipartFile("license","license.png","image/png",image())).file(new MockMultipartFile("identity","identity.png","image/png",image()));
        return response(mvc.perform(multipart),correct?201:400).path("id").asLong();
    }
    private long draft(String seller,String name,int stock) throws Exception {
        String path=response(mvc.perform(multipart("/api/images").file(new MockMultipartFile("image","item.png","image/png",image())).header("Authorization","Bearer "+seller)),201).path("path").asText();
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        return request("POST","/merchant/products",seller,Map.of("name",name,"category","Books","originalPrice",10000,"price",6000,"dimensions","A4","instructions","Keep dry","conditionGrade","九成新","stock",stock,"images",List.of(path)),201).path("id").asLong();
    }
    private void publish(String admin,String seller,long item) throws Exception {
        request("PUT","/merchant/products/"+item+"/submission",seller,null,200);
        request("PUT","/admin/products/"+item+"/approval",admin,Map.of("approved",true),200);
    }
    private String action(long order,String segment){return "/orders/"+order+segment;}
    private long balance(String token) throws Exception{return request("GET","/me",token,null,200).path("balance").asLong();}
    @Test void approvalCheckoutAutoSettlementReturnsAndRestrictions() throws Exception {
        String admin=login("admin",201).path("token").asText();String buyerName="buyer_"+suffix,sellerName="seller_"+suffix,otherName="other_"+suffix;
        register(buyerName,"BUYER",false);long buyerId=register(buyerName,"BUYER",true),sellerId=register(sellerName,"MERCHANT",true),otherId=register(otherName,"MERCHANT",true);
        login(buyerName,403);request("GET","/admin/members",null,null,401);
        for(long id:List.of(buyerId,sellerId,otherId))request("PUT","/admin/members/"+id+"/approval",admin,Map.of("approved",true),200);
        String buyer=login(buyerName,201).path("token").asText(),seller=login(sellerName,201).path("token").asText(),other=login(otherName,201).path("token").asText();
        request("GET","/admin/members",buyer,null,403);
        mvc.perform(get("/api/admin/members/"+sellerId+"/documents/license").header("Authorization","Bearer "+admin)).andExpect(status().isOk());
        long first=draft(seller,"Test_A_"+suffix,2),second=draft(other,"Test_B_"+suffix,1);
        publish(admin,seller,first);publish(admin,other,second);
        String bannerImage=response(mvc.perform(multipart("/api/images").file(new MockMultipartFile("image","banner.png","image/png",image())).header("Authorization","Bearer "+admin)),201).path("path").asText();
        long bannerId=request("POST","/admin/banners",admin,Map.of("title","Feature "+suffix,"imagePath",bannerImage,"productId",first,"sortOrder",1,"enabled",true),201).path("id").asLong();
        assertTrue(request("GET","/banners",null,null,200).toString().contains(suffix));
        request("PUT","/admin/banners/"+bannerId,admin,Map.of("title","Feature "+suffix,"imagePath",bannerImage,"merchantId",sellerId,"sortOrder",2,"enabled",false),200);
        assertFalse(request("GET","/banners",null,null,200).toString().contains(suffix));
        request("DELETE","/admin/banners/"+bannerId,admin,null,200);
        var catalog=request("GET","/products?term="+suffix+"&sort=priceAsc",null,null,200);
        assertEquals(2,catalog.size());assertEquals(sellerId,catalog.get(1).path("merchantId").asLong());
        request("PUT","/admin/merchants/"+sellerId+"/level",admin,Map.of("level",5),200);
        long unselected=draft(other,"Test_C_"+suffix,2);
        publish(admin,other,unselected);
        for(long id:List.of(first,second,unselected))request("PUT","/cart/items/"+id,buyer,Map.of("quantity",1),200);
        request("PUT","/merchant/products/"+unselected+"/delisting",other,null,200);
        var selected=List.of(first,second);
        var checkout=Map.of("points",0,"productIds",selected);
        request("POST","/orders",buyer,Map.of("points",0),400);
        request("POST","/orders",buyer,Map.of("points",0,"productIds",List.of()),400);
        request("POST","/orders",buyer,Map.of("points",0,"productIds",List.of(first,first)),400);
        request("POST","/orders",buyer,Map.of("points",0,"productIds",List.of(first,Long.MAX_VALUE)),409);
        request("PUT","/blocks/"+buyerId,other,Map.of("text","Store restriction"),200);
        request("POST","/orders",buyer,checkout,403);
        request("DELETE","/blocks/"+buyerId,other,null,200);
        request("PUT","/blocks/"+buyerId,admin,Map.of("text","Platform restriction"),200);
        request("POST","/orders",buyer,checkout,403);
        request("DELETE","/blocks/"+buyerId,admin,null,200);
        request("POST","/admin/members/"+buyerId+"/recharges",admin,Map.of("cents",9000),201);
        request("POST","/orders",buyer,checkout,409);
        assertEquals(9000,balance(buyer));assertEquals(3,request("GET","/cart/items",buyer,null,200).size());
        assertEquals(2,request("GET","/products/"+first,null,null,200).path("product").path("stock").asInt());
        request("POST","/admin/members/"+buyerId+"/recharges",admin,Map.of("cents",10000),201);
        sql.update("UPDATE member SET points=12100 WHERE id=?",buyerId);
        request("POST","/orders",buyer,Map.of("points",12100,"productIds",selected),400);
        sql.update("UPDATE member SET points=100 WHERE id=?",buyerId);
        long initialEscrow=request("GET","/admin/account",admin,null,200).path("escrow").asLong();
        var batch=request("POST","/orders",buyer,Map.of("points",100,"productIds",selected),201);
        assertEquals(2,batch.size());assertEquals(batch.get(0).path("batchId"),batch.get(1).path("batchId"));
        assertEquals(first,batch.get(0).path("productId").asLong());assertEquals(second,batch.get(1).path("productId").asLong());
        var cart=request("GET","/cart/items",buyer,null,200);
        assertEquals(1,cart.size());assertEquals(1,cart.get(0).path("quantity").asInt());
        assertEquals(unselected,cart.get(0).path("product").path("id").asLong());assertEquals(2,cart.get(0).path("product").path("stock").asInt());
        long left=batch.get(0).path("id").asLong(),right=batch.get(1).path("id").asLong();
        assertEquals(7100,balance(buyer));assertEquals(initialEscrow+12000,request("GET","/admin/account",admin,null,200).path("escrow").asLong());
        request("PUT",action(left,"/shipment"),seller,Map.of("reference","TEST-01"),200);
        request("PUT",action(right,"/shipment"),other,Map.of("reference","TEST-02"),200);
        request("PUT",action(left,"/receipt"),buyer,null,200);assertEquals(5940,balance(seller));
        request("PUT",action(left,"/receipt"),buyer,null,409);assertEquals(5940,balance(seller));
        request("POST",action(left,"/reviews"),buyer,Map.of("stars",5,"serviceStars",4,"content","Excellent"),201);
        assertEquals(1,request("GET","/products/"+first,null,null,200).path("reviews").size());
        request("POST",action(left,"/reviews"),seller,Map.of("stars",5,"content","Good buyer"),201);
        request("POST",action(left,"/return"),buyer,Map.of("text","Return request"),201);
        request("PUT",action(left,"/return/shipment"),buyer,Map.of("reference","RETURN"),409);
        request("PUT",action(left,"/return/decision"),seller,Map.of("approved",true),200);
        request("PUT",action(left,"/return/shipment"),buyer,Map.of("reference","RETURN"),200);
        assertEquals("RETURN_SHIPPED",request("GET","/orders?filter=returns",buyer,null,200).get(0).path("status").asText());
        request("PUT",action(left,"/return/receipt"),seller,null,200);
        assertEquals(0,balance(seller));assertEquals(13000,balance(buyer));
        request("POST",action(left,"/reviews"),seller,Map.of("stars",3,"content","Return feedback","type","RETURN"),201);
        assertEquals(50.0,request("GET","/buyers/"+buyerId+"/rating",seller,null,200).path("rating").path("goodRate").asDouble());
        sql.update("UPDATE market_order SET shipped_at=UTC_TIMESTAMP()-INTERVAL 8 DAY WHERE id=?",right);sweeper.run();assertEquals(5994,balance(other));
        sql.update("UPDATE market_order SET completed_at=UTC_TIMESTAMP()-INTERVAL 25 HOUR WHERE id=?",right);sweeper.run();
        assertEquals(160,request("GET","/me",buyer,null,200).path("points").asLong());
        request("POST",action(right,"/return"),buyer,Map.of("text","Too late"),409);
        assertEquals(initialEscrow,request("GET","/admin/account",admin,null,200).path("escrow").asLong());
        request("PUT","/admin/merchants/"+sellerId+"/ban",admin,Map.of("hours",2),200);
        request("PUT","/merchant/products/"+first+"/submission",seller,null,403);
        sql.update("UPDATE member SET banned_until=UTC_TIMESTAMP()-INTERVAL 1 HOUR WHERE id=?",sellerId);sweeper.run();
        assertTrue(request("GET","/me",seller,null,200).path("bannedUntil").isNull());
        request("PUT","/admin/merchants/"+sellerId+"/closure",admin,Map.of("enabled",true),200);
        assertEquals(0,request("GET","/products?shop="+sellerId,null,null,200).size());
        assertEquals(first,request("GET","/merchant/products?status=OFFLINE",seller,null,200).get(0).path("id").asLong());
    }
}
