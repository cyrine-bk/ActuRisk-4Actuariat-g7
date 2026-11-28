package com.awd.gateway;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * Applique l'algorithme Random uniquement au service policy-service.
 * Les autres services gardent l'algorithme par defaut.
 */
@Configuration
@LoadBalancerClient(name = "policy-service", configuration = PolicyLoadBalancerConfig.class)
public class LoadBalancerConfig {
}
