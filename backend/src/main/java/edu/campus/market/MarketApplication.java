package edu.campus.market;
import java.time.Clock;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
// Boot auto-configures MVC, the datasource, MyBatis-Plus and the transaction manager.
@SpringBootApplication
@MapperScan("edu.campus.market.mapper")
@EnableScheduling
public class MarketApplication {
    public static void main(String[] args) { SpringApplication.run(MarketApplication.class, args); }
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean Clock clock() { return Clock.systemUTC(); }
}
