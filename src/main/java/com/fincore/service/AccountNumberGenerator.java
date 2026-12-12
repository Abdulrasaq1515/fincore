package com.fincore.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountNumberGenerator {

    private final JdbcTemplate jdbcTemplate;

    public String next() {
        Long seq = jdbcTemplate.queryForObject("SELECT nextval('wallet_account_seq')", Long.class);
        return String.format("%010d", seq);
    }
}
