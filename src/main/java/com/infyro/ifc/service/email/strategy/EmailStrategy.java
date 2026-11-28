package com.infyro.ifc.service.email.strategy;

import com.infyro.ifc.dto.email.EmailMessage;
import com.infyro.ifc.enums.EmailProvider;

public interface EmailStrategy {
    EmailProvider getProvider();
    void send(EmailMessage message);
}
