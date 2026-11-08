package com.workflowplatform.core.identityaccess.organization.integration.adapter;

import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationEmailPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class OrganizationEmailAdapter implements OrganizationEmailPort {

    private static final Logger log = LoggerFactory.getLogger(OrganizationEmailAdapter.class);

    @Override
    public void sendVerificationEmail(String email, String displayName, String rawToken) {
        log.info(
                "email_dispatch type=verification recipient={} displayName={} tokenPrefix={}",
                email,
                displayName,
                prefix(rawToken));
    }

    @Override
    public void sendInvitationEmail(
            String email, String organizationName, String inviterDisplayName, String rawToken) {
        log.info(
                "email_dispatch type=invitation recipient={} organization={} inviter={} tokenPrefix={}",
                email,
                organizationName,
                inviterDisplayName,
                prefix(rawToken));
    }

    private static String prefix(String rawToken) {
        if (rawToken == null || rawToken.length() < 8)
            return "***";
        return rawToken.substring(0, 8) + "...";
    }
}