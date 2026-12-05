package edu.campus.market.service;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.market.entity.Entities.Session;
import edu.campus.market.mapper.SessionMapper;
import java.util.function.LongConsumer;
import java.util.List;
import org.slf4j.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
public class Sweeper {
    private static final Logger LOG=LoggerFactory.getLogger(Sweeper.class);
    private final TradeService trade;
    private final AdminService admin;
    private final SessionMapper sessions;
    public Sweeper(TradeService trade,AdminService admin,SessionMapper sessions){this.trade=trade;this.admin=admin;this.sessions=sessions;}
    // Calls another bean so every order goes through Spring's transaction proxy.
    @Scheduled(fixedDelayString="${market.sweep-ms}",initialDelayString="${market.sweep-ms}")
    public void run(){
        process(trade.dueReceipts(),id->trade.receive(id,null));process(trade.duePoints(),trade::releasePoints);
        admin.expireBans();sessions.delete(new QueryWrapper<Session>().le("expires_at",trade.now()));
    }
    private void process(List<Long> ids,LongConsumer action){for(long id:ids)try{action.accept(id);}catch(RuntimeException ex){LOG.error("Scheduled processing failed for order {}",id,ex);}}
}
