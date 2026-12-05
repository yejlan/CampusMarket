package edu.campus.market.entity;
import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
public final class Entities {
    private Entities() {}
    @TableName("member") public static class Member {
        @TableId(type=IdType.AUTO) public Long id;
        public String loginId,passwordHash,role,status,name,phone,email,city,gender,bankAccount,licenseKey,identityKey;
        public Integer merchantLevel;
        public Long balance,points;
        public LocalDateTime bannedUntil,createdAt;
        public Boolean shopClosed;
    }
    @TableName("login_session") public static class Session {
        @TableId(type=IdType.INPUT) public String id;
        public Long memberId;
        public LocalDateTime expiresAt;
    }
    @TableName("fee_level") public static class Fee {
        @TableId(type=IdType.INPUT) public Integer id;
        public Integer basisPoints;
    }
    @TableName("market_account") public static class Account {
        @TableId(type=IdType.INPUT) public Integer id;
        public Long escrow,fees;
    }
    @TableName("media_file") public static class Media {
        @TableId(type=IdType.INPUT) public String id;
        public Long ownerId;
    }
    @TableName("product") public static class Product {
        @TableId(type=IdType.AUTO) public Long id;
        public Long merchantId,originalPrice,price;
        public String name,category,dimensions,instructions,conditionGrade,status,images;
        public Boolean negotiable;
        public Integer stock,sales;
        public LocalDateTime createdAt;
    }
    @TableName("cart_item") public static class Cart {
        @TableId(type=IdType.AUTO) public Long id;
        public Long buyerId,productId;
        public Integer quantity;
    }
    @TableName("market_order") public static class Order {
        @TableId(type=IdType.AUTO) public Long id;
        public String batchId,productName,status,returnReason,shippingRef,returnRef;
        public Long buyerId,merchantId,productId,gross,cash,spentPoints,earnedPoints,fee;
        public Integer quantity,feeBps;
        public Boolean pointsReleased;
        public LocalDateTime createdAt,shippedAt,completedAt;
    }
    @TableName("review") public static class Review {
        @TableId(type=IdType.AUTO) public Long id;
        public Long orderId,productId,authorId,subjectId;
        public String kind,content;
        public Integer stars,serviceStars;
        public LocalDateTime createdAt;
    }
    @TableName("buyer_block") public static class Block {
        @TableId(type=IdType.AUTO) public Long id;
        public Long ownerId,buyerId;
        public String reason;
    }
    @TableName("banner") public static class Banner {
        @TableId(type=IdType.AUTO) public Long id;
        public String title,imagePath;
        public Long productId,merchantId;
        public Integer sortOrder;
        public Boolean enabled;
    }
    @TableName("ledger_entry") public static class Ledger {
        @TableId(type=IdType.AUTO) public Long id;
        public Long memberId,orderId,cashDelta,pointsDelta,escrowDelta,feeDelta;
        public String kind;
        public LocalDateTime createdAt;
    }
}
