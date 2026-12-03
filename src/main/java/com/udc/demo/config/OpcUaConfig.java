package com.udc.demo.config;

import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.identity.UsernameProvider;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;
import org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText;
import org.eclipse.milo.opcua.stack.core.types.enumerated.MessageSecurityMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(
        name = "opcua.enabled",
        havingValue = "true")
public class OpcUaConfig {

    @Bean
    public OpcUaClient opcUaClient(
            @Value("${opcua.endpoint}")
            String endpointUrl,
            @Value("${opcua.username}")
            String username,
            @Value("${opcua.password}")
            String password
    ) throws Exception {

        return OpcUaClient.create(
                endpointUrl,

                endpoints -> endpoints.stream()
                        .filter(endpoint ->
                                SecurityPolicy.None
                                        .getUri()
                                        .equals(
                                                endpoint
                                                        .getSecurityPolicyUri()))
                        .filter(endpoint ->
                                endpoint.getSecurityMode()
                                        == MessageSecurityMode.None)
                        .filter(endpoint ->
                                endpointUrl.equals(
                                        endpoint.getEndpointUrl()))
                        .findFirst(),

                transportBuilder -> {
                },

                configBuilder -> configBuilder
                        .setApplicationName(
                                LocalizedText.english(
                                        "demo-kepware-opcua-client"))
                        .setApplicationUri(
                                "urn:com:udc:demo:kepware:opcua-client")
                        .setIdentityProvider(
                                new UsernameProvider(
                                        username,
                                        password)));
    }
}