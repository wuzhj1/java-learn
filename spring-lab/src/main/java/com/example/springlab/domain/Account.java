package com.example.springlab.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对应 {@code account} 表的领域对象。
 *
 * <p>属性名采用驼峰，配合 {@code mybatis.configuration.map-underscore-to-camel-case=true}
 * 与列名 {@code id/name/balance/deleted/create_time} 自动映射。
 *
 * <p>必须实现 {@link Serializable}：二级缓存（{@code <cache/>}）默认用 {@code SerializedCache}
 * 序列化缓存对象，缓存了不可序列化的类会抛 {@code NotSerializableException}（本机实测）。
 */
public class Account implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private BigDecimal balance;
    private Boolean deleted;
    private LocalDateTime createTime;

    public Account() {
    }

    public Account(String name, BigDecimal balance) {
        this.name = name;
        this.balance = balance;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "Account{id=" + id + ", name='" + name + "', balance=" + balance
                + ", deleted=" + deleted + ", createTime=" + createTime + '}';
    }
}
