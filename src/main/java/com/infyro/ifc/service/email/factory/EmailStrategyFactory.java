package com.infyro.ifc.service.email.factory;

import com.infyro.ifc.enums.EmailProvider;
import com.infyro.ifc.service.email.strategy.EmailStrategy;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class EmailStrategyFactory {

    private final Map<EmailProvider, EmailStrategy> strategies;

    public EmailStrategyFactory(List<EmailStrategy> emailStrategies) {

        Map<EmailProvider, EmailStrategy> strategyMap = new EnumMap<>(EmailProvider.class);

        for (EmailStrategy strategy : emailStrategies) {
            EmailStrategy existing = strategyMap.putIfAbsent(
                    strategy.getProvider(),
                    strategy
            );

            if (existing != null) {
                throw new IllegalStateException("Duplicate email strategy: "+strategy.getProvider());
            }
        }

        this.strategies = Map.copyOf(strategyMap);
    }

    public EmailStrategy getStrategy(EmailProvider provider) {

        EmailStrategy strategy = strategies.get(provider);

        if (strategy == null) {
            throw new IllegalStateException("Email provider is not configured: " + provider);
        }

        return strategy;
    }
}
