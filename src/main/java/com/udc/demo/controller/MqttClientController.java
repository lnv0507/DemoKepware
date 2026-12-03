package com.udc.demo.controller;

import com.udc.demo.dto.CreateMqttClientRequest;
import com.udc.demo.dto.CreateMqttIotItemRequest;
import com.udc.demo.service.MqttClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/iot-gateway/mqtt-clients")
@RequiredArgsConstructor
public class MqttClientController {

        private final MqttClientService mqttClientService;

        @PostMapping
        public ResponseEntity<Object> create(
                @RequestBody CreateMqttClientRequest request) {

                return ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(
                                mqttClientService.createMqttClient(
                                        request));
        }

        @GetMapping
        public Object getAll() {

                return mqttClientService.getMqttClients();
        }

        @GetMapping("/{clientName}")
        public Object getByName(
                @PathVariable String clientName) {

                return mqttClientService.getMqttClient(
                        clientName);
        }

        @PostMapping("/{clientName}/iot-items")
        public ResponseEntity<Object> createItem(
                @PathVariable String clientName,
                @RequestBody CreateMqttIotItemRequest request) {

                return ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(
                                mqttClientService.createIotItem(
                                        clientName,
                                        request));
        }

        @GetMapping("/{clientName}/iot-items")
        public Object getItems(
                @PathVariable String clientName) {

                return mqttClientService.getIotItems(
                        clientName);
        }

        @DeleteMapping("/{clientName}")
        public ResponseEntity<Void> delete(
                @PathVariable String clientName) {

                mqttClientService.deleteMqttClient(
                        clientName);

                return ResponseEntity
                        .noContent()
                        .build();
        }

        @PostMapping("/cycle")
        public ResponseEntity<Object> createCycleClient(
                @RequestParam String name,
                @RequestParam String brokerUrl,
                @RequestParam String topic,
                @RequestParam Long rateMs) {

                return ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(
                                mqttClientService.createCycleClient(
                                        name,
                                        brokerUrl,
                                        topic,
                                        rateMs));
        }

        @PostMapping("/onchange")
        public ResponseEntity<Object> createOnChangeClient(
                @RequestParam String name,
                @RequestParam String brokerUrl,
                @RequestParam String topic) {

                return ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(
                                mqttClientService.createOnChangeClient(
                                        name,
                                        brokerUrl,
                                        topic));
        }
}