package edu.campus.market.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.campus.market.entity.Entities.Account;
import org.apache.ibatis.annotations.Select;
public interface AccountMapper extends BaseMapper<Account> {
    @Select("SELECT * FROM market_account WHERE id=1 FOR UPDATE") Account lock();
}
