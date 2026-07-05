package com.agentinsight.config;

import com.agentinsight.cost.service.PricingProperties;
import com.agentinsight.contextrecommendation.config.ContextRecommendationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({AgentInsightProperties.class, PricingProperties.class, ContextRecommendationProperties.class})
public class AppConfig {}
