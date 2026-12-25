package com.example.springlab.mapper;

import com.example.springlab.domain.Account;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 演示 MyBatis 的 Mapper 接口。
 *
 * <p>对应 {@code src/main/resources/mapper/AccountMapper.xml}（同命名空间），
 * 演示 {@code #{} vs ${}}、动态 SQL（if/where/foreach/choose）、resultMap、
 * useGeneratedKeys、一级/二级缓存、批量插入。
 */
public interface AccountMapper {

    /** 全部查询，走二级缓存（{@code <cache/>}）。 */
    List<Account> findAll();

    /** 按 id 查询（resultType 自动映射）。 */
    Account findById(@Param("id") Long id);

    /** 按名字精确查询（#{}, 参数占位符，防注入）。 */
    Account findByName(@Param("name") String name);

    /** 按名字模糊查询（${}, 字符串拼接，演示注入风险；仅教学用，生产别用）。 */
    List<Account> findByNameLikeInject(@Param("name") String name);

    /** 动态 SQL：if + where（去前导 AND/OR）。 */
    List<Account> search(@Param("name") String name, @Param("minBalance") BigDecimal minBalance);

    /** 动态 SQL：choose/when/otherwise。 */
    List<Account> searchByOrder(@Param("order") String order);

    /** 动态 SQL：foreach 批量查 id in (...)。 */
    List<Account> findByIds(@Param("ids") List<Long> ids);

    /** useGeneratedKeys 回填主键。 */
    int insert(Account account);

    /** 批量插入（foreach），返回影响行数。 */
    int insertBatch(@Param("list") List<Account> list);

    /** 更新余额。 */
    int updateBalance(@Param("id") Long id, @Param("balance") BigDecimal balance);

    /** 清空表（测试用）。 */
    int deleteAll();
}
