package com.lember.ordlybot.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler

@Configuration
@EnableScheduling
class SchedulingConfig {
	@Bean(destroyMethod = "shutdown")
	fun taskScheduler(): ThreadPoolTaskScheduler =
		ThreadPoolTaskScheduler().apply {
			poolSize = 2
			setThreadNamePrefix("ordlybot-scheduler-")
			initialize()
		}
}
