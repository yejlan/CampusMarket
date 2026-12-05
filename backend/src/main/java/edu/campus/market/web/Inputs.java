package edu.campus.market.web;
import java.util.List;
import javax.validation.constraints.*;
public final class Inputs {
    private Inputs() {}
    public record Login(@NotBlank @Size(max=32) String loginId,@NotBlank @Size(max=72) String password){}
    public record Registration(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{3,32}") String loginId,
        @NotBlank @Size(min=8,max=72) String password,@NotBlank @Pattern(regexp="BUYER|MERCHANT") String role,
        @NotBlank @Size(max=60) String name,@NotBlank @Pattern(regexp="[0-9]{7,20}") String phone,
        @Email @Size(max=120) String email,@Size(max=60) String city,@NotBlank @Pattern(regexp="男|女|其他") String gender,
        @NotBlank @Pattern(regexp="[0-9]{16}") String bankAccount,@NotBlank String captchaId,@NotBlank String captchaCode){}
    public record Profile(@NotBlank @Size(max=60) String name,@NotBlank @Pattern(regexp="[0-9]{7,20}") String phone,
        @Email @Size(max=120) String email,@Size(max=60) String city,@NotBlank @Pattern(regexp="男|女|其他") String gender,
        @Pattern(regexp="[0-9]{16}") String bankAccount){}
    public record ProductInput(@NotBlank @Size(max=100) String name,@NotBlank @Size(max=60) String category,
        @Min(1) @Max(100000000) long originalPrice,@Min(1) @Max(100000000) long price,
        @NotBlank @Size(max=80) String dimensions,@NotBlank @Size(max=2200) String instructions, boolean negotiable,
        @NotBlank @Pattern(regexp="全新|九成新|八成新|七成新|有使用痕迹") String conditionGrade,
        @Min(1) @Max(100000) int stock,@NotEmpty @Size(max=8) List<@NotBlank String> images){}
    public record Quantity(@Min(1) @Max(1000) int quantity){}
    public record Checkout(@Min(0) long points,@NotEmpty List<@NotNull @Positive Long> productIds){}
    public record Flag(@NotNull Boolean approved){}
    public record Switch(@NotNull Boolean enabled){}
    public record Level(@Min(1) @Max(15) int level){}
    public record Ban(@Min(1) @Max(8760) int hours){}
    public record Recharge(@Min(1) @Max(100000000) long cents){}
    public record Text(@NotBlank @Size(max=500) String text){}
    public record Shipping(@NotBlank @Size(max=100) String reference){}
    public record Rating(@Min(1) @Max(5) int stars,@Min(1) @Max(5) Integer serviceStars,@NotBlank @Size(max=1000) String content,
        @Pattern(regexp="PURCHASE|RETURN") String type){}
    public record BannerInput(@NotBlank @Size(max=100) String title,@NotBlank String imagePath,Long productId,Long merchantId, @Min(0) @Max(10000) int sortOrder,boolean enabled){}
}
