package com.lember.ordlybot.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import org.springframework.data.relational.core.dialect.AnsiDialect
import org.springframework.data.relational.core.dialect.Dialect

@Configuration
class JdbcDialectConfig {

    @Bean
    @Primary
    fun sqliteDialect(): Dialect {
        return AnsiDialect.INSTANCE
    }
}
