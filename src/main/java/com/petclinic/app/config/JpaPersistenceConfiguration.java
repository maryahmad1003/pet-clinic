package com.petclinic.app.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration(proxyBeanMethods = false)
@Import(DataSourceAutoConfiguration.class)
@EntityScan(basePackages = "com.petclinic.app.jpa.domain")
@EnableJpaRepositories(basePackages = "com.petclinic.app.jpa.repository", transactionManagerRef = "transactionManager")
public class JpaPersistenceConfiguration {}
