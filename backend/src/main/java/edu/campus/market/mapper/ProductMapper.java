package edu.campus.market.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.campus.market.entity.Entities.Product;
import org.apache.ibatis.annotations.*;
import java.util.*;
public interface ProductMapper extends BaseMapper<Product> {
    @Select("""
      <script> SELECT p.*,m.name AS merchantName,COALESCE(r.rate,0) AS goodRate,COALESCE(r.total,0) AS reviewCount
      FROM product p JOIN member m ON p.merchant_id=m.id LEFT JOIN
       (SELECT product_id,COUNT(*) total,ROUND(100*AVG(stars &gt;= 4),1) rate FROM review WHERE kind='PRODUCT' GROUP BY product_id) r ON r.product_id=p.id
      WHERE p.status='PUBLISHED' AND p.stock&gt;0 AND m.status='ACTIVE' AND m.shop_closed=0
      <if test='shop != null'> AND p.merchant_id=#{shop} </if>
      <if test='term != null'> AND LOCATE(#{term},p.name)&gt;0 </if>
      ORDER BY <choose><when test='sort == "priceAsc"'>p.price ASC,</when><when test='sort == "priceDesc"'>p.price DESC,</when>
      <when test='sort == "sales"'>p.sales DESC,</when><when test='sort == "rating"'>goodRate DESC,reviewCount DESC,</when></choose> p.id DESC
      LIMIT 24 OFFSET #{offset} </script>
      """) List<Map<String,Object>> search(@Param("shop") Long shop,@Param("term") String term,@Param("sort") String sort,@Param("offset") int offset);
}
