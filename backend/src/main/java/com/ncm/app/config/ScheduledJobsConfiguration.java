package com.ncm.app.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on the jobs in {@code app.task}. The migrate step never loads this (decision 0002). */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(EmailLogSettings.class)
class ScheduledJobsConfiguration {}
