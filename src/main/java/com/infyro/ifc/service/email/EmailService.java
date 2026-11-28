package com.infyro.ifc.service.email;

import com.infyro.ifc.dto.email.EmailMessage;
import com.infyro.ifc.enums.EmailProvider;
import com.infyro.ifc.service.email.factory.EmailStrategyFactory;
import com.infyro.ifc.service.email.strategy.EmailStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final EmailStrategy strategy;

    public EmailService(
            EmailStrategyFactory factory,
            @Value("${app.email.provider:GMAIL}")
            EmailProvider provider
    ) {
        this.strategy = factory.getStrategy(provider);
    }

    public void sendEmail(EmailMessage message) {
        strategy.send(message);
    }
}
