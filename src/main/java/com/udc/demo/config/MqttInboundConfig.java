package com.udc.demo.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.integration.core.MessageProducer;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;

@Configuration
@EnableIntegration
@RequiredArgsConstructor
@Slf4j
@EnableConfigurationProperties(MqttProperties.class)
public class MqttInboundConfig {

    private final MqttProperties properties;

    @Bean
    public MessageChannel mqttInputChannel() {
        return new DirectChannel();
    }

    @Bean
    public MqttPahoClientFactory mqttClientFactory() {

        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[] { properties.brokerUrl() });
        options.setAutomaticReconnect(true);
        options.setCleanSession(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(30);

        if (properties.username() != null && !properties.username().isBlank()) {
            options.setUserName(properties.username());
        }
        if (properties.password() != null && !properties.password().isBlank()) {
            options.setPassword(properties.password().toCharArray());
        }

        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        factory.setConnectionOptions(options);
        return factory;
    }

    @Bean
    public MessageProducer mqttInboundAdapter(MqttPahoClientFactory factory, DirectChannel mqttInputChannel) {

        MqttPahoMessageDrivenChannelAdapter adapter = new MqttPahoMessageDrivenChannelAdapter(
                properties.clientId(),
                factory,
                properties.topic());

        adapter.setQos(properties.effectiveQos());
        adapter.setCompletionTimeout(
                properties.effectiveCompletionTimeoutMs());

        adapter.setConverter(
                new DefaultPahoMessageConverter());

        adapter.setOutputChannel(mqttInputChannel);

        return adapter;
    }

    @Bean
    public IntegrationFlow mqttInboundFlow(MessageChannel mqttInputChannel, MqttMessageHandler handler) {
        return IntegrationFlow.from(mqttInputChannel)
                .handle(message -> {
                    String topic = (String) message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC);
                    String payload = message.getPayload().toString();
                    handler.handleMessage(payload, topic);
                })
                .get();
    }
}
