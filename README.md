# Demo Kepware Integration Project

## Overview

This project is a Spring Boot (`4.1.2`, Java `21`) Industrial IoT middleware platform integrating with:

- **Kepware Configuration REST API** (Channels, Devices, Tag Groups, Tags, IoT Gateway)
- **Kepware IoT Gateway (MQTT)** (Cycle & OnChange telemetry ingestion)
- **Kepware OPC-UA Server** (via Eclipse Milo `1.1.6`)
- **PostgreSQL Database** (Master data, time-series readings, alert rules, and alerts)

> For the detailed requirement-by-requirement (1–18) Vietnamese implementation breakdown and gap analysis, see [IMPLEMENTATION_GUIDE.md](./IMPLEMENTATION_GUIDE.md).

---

## Source Code Structure

```text
src
└── main
    ├── java
    │   └── com.udc.demo
    │       ├── DemoKepwareApplication.java
    │       │
    │       ├── cache
    │       │   ├── CacheKeys.java
    │       │   └── CacheNames.java
    │       │
    │       ├── config
    │       │   ├── CacheConfig.java
    │       │   ├── KepwareConfigClient.java
    │       │   ├── KepwareHttpRetryStrategy.java
    │       │   ├── KepwareRetryProperties.java
    │       │   ├── MqttInboundConfig.java
    │       │   ├── MqttMessageHandler.java
    │       │   ├── MqttProperties.java
    │       │   ├── OpcUaConfig.java
    │       │   └── RestClientConfig.java
    │       │
    │       ├── controller
    │       │   ├── AlertController.java
    │       │   ├── AssetAlertRuleController.java
    │       │   ├── AssetController.java
    │       │   ├── AssetOpcUaController.java
    │       │   ├── ChannelController.java
    │       │   ├── DeviceController.java
    │       │   ├── MqttClientController.java
    │       │   ├── OpcUaController.java
    │       │   ├── RestServerController.java
    │       │   ├── SignalController.java
    │       │   ├── SignalGroupController.java
    │       │   ├── SignalReadingExportController.java
    │       │   └── TagGroupController.java
    │       │
    │       ├── dto
    │       │   ├── alert
    │       │   │   ├── AlertActionRequest.java
    │       │   │   ├── AlertConditionRequest.java
    │       │   │   ├── AlertConditionResponse.java
    │       │   │   ├── AlertResponse.java
    │       │   │   ├── AlertRuleRequest.java
    │       │   │   ├── AlertRuleResponse.java
    │       │   │   └── ConditionEvaluationResult.java
    │       │   ├── AssetEnableRequest.java
    │       │   ├── AssetEnableResponse.java
    │       │   ├── AssetRequest.java
    │       │   ├── CreateChannelRequest.java
    │       │   ├── CreateDeviceRequest.java
    │       │   ├── CreateMqttClientRequest.java
    │       │   ├── CreateMqttIotItemRequest.java
    │       │   ├── CreateRestServerRequest.java
    │       │   ├── CreateSignalRequest.java
    │       │   ├── CreateTagGroupRequest.java
    │       │   ├── DeviceResponse.java
    │       │   ├── KepwareMessage.java
    │       │   ├── KepwareTagValue.java
    │       │   ├── SignalGroupRequest.java
    │       │   ├── SignalReadingExportRequest.java
    │       │   ├── SignalReadingExportResult.java
    │       │   ├── SignalReadingExportRow.java
    │       │   ├── UpdateKepwareResourceRequest.java
    │       │   └── WriteTagRequest.java
    │       │
    │       ├── entity
    │       │   ├── AlertConditionEntity.java
    │       │   ├── AlertEntity.java
    │       │   ├── AlertRuleEntity.java
    │       │   ├── ChannelEntity.java
    │       │   ├── DeviceEntity.java
    │       │   ├── SignalGroupEntity.java
    │       │   ├── SignalMasterEntity.java
    │       │   └── SignalReadingEntity.java
    │       │
    │       ├── enums
    │       │   ├── AlertConditionLogic.java
    │       │   ├── AlertConditionOperator.java
    │       │   ├── AlertSeverity.java
    │       │   └── AlertStatus.java
    │       │
    │       ├── exception
    │       │   ├── GlobalExceptionHandler.java
    │       │   ├── HandleError.java
    │       │   └── KepwareApiException.java
    │       │
    │       ├── logging
    │       │   └── RequestIdFilter.java
    │       │
    │       ├── repository
    │       │   ├── alert
    │       │   │   ├── AlertRepository.java
    │       │   │   └── AlertRuleRepository.java
    │       │   ├── ChannelRepository.java
    │       │   ├── DeviceRepository.java
    │       │   ├── SignalGroupRepository.java
    │       │   ├── SignalMasterRepository.java
    │       │   └── SignalReadingRepository.java
    │       │
    │       └── service
    │           ├── alert
    │           │   ├── AlertConditionMvelService.java
    │           │   ├── AlertEvaluationService.java
    │           │   ├── AlertRuleService.java
    │           │   └── AlertService.java
    │           ├── AssetOpcUaService.java
    │           ├── AssetService.java
    │           ├── ChannelService.java
    │           ├── DeviceService.java
    │           ├── KepwareTelemetryService.java
    │           ├── MqttClientService.java
    │           ├── MvelSignalFilterService.java
    │           ├── OpcUaClientService.java
    │           ├── RestServerService.java
    │           ├── SignalGroupService.java
    │           ├── SignalReadingCsvExportService.java
    │           ├── SignalService.java
    │           ├── TagGroupService.java
    │           └── TelemetryPersistenceService.java
    │
    └── resources
        ├── application.properties
        └── db/migration
            ├── V1__create_device_master.sql
            ├── V2__create_signal_master_and_reading.sql
            ├── V3__signal_metadata.sql
            ├── V4__create_channel_master.sql
            └── V5__create_signal_group_master.sql
```

---

## Main Capabilities & Endpoints

### 1. Channel Management
- **Controller / Service:** `ChannelController`, `ChannelService`, `ChannelEntity`, `ChannelRepository`
- **Endpoints (`/api/channels`):**
  - `GET /api/channels`
  - `GET /api/channels/{channelName}`
  - `POST /api/channels`
  - `PUT /api/channels/{channelName}` (uses `UpdateKepwareResourceRequest`)
  - `DELETE /api/channels/{channelName}`

### 2. Device & Asset Provisioning
- **Controller / Service:** `DeviceController`, `DeviceService`, `AssetController`, `AssetService`, `DeviceEntity`, `DeviceRepository`
- **Device Endpoints (`/api/channels/{channelName}/devices`):**
  - `GET /api/channels/{channelName}/devices`
  - `GET /api/channels/{channelName}/devices/{deviceName}`
  - `POST /api/channels/{channelName}/devices`
  - `PUT /api/channels/{channelName}/devices/{deviceName}` (uses `UpdateKepwareResourceRequest`)
  - `DELETE /api/channels/{channelName}/devices/{deviceName}`
- **Asset Endpoints (`/api/assets`):**
  - `POST /api/assets` (provisions a `Modbus TCP/IP Ethernet` device with `deviceIdString = "<ipAddress>.1"`)
  - `PUT /api/assets/{assetCode}`
  - `DELETE /api/assets/{channelName}/{assetCode}`

### 3. Signal Groups & Signals (Tags)
- **Kepware Tag Groups (`TagGroupController`, `TagGroupService`):**
  - `GET|POST /api/channels/{channelName}/devices/{deviceName}/signal-groups`
  - `GET|PUT|DELETE /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}`
- **DB Signal Groups (`SignalGroupController`, `SignalGroupService`, `SignalGroupEntity`):**
  - `GET|POST /api/assets/{channelName}/{deviceName}/groups`
  - `PUT|DELETE /api/assets/{channelName}/{deviceName}/groups/{groupName}`
- **Signals (`SignalController`, `SignalService`, `SignalMasterEntity`):**
  - `GET|POST /api/channels/{channelName}/devices/{deviceName}/signals`
  - `GET|POST /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals`
  - `GET|PUT|DELETE /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals/{signalName}`

### 4. IoT Gateway (MQTT Clients & REST Servers)
- **MQTT Clients (`MqttClientController`, `MqttClientService`, `KepwareConfigClient`):**
  - `GET|POST /api/iot-gateway/mqtt-clients`
  - `GET|DELETE /api/iot-gateway/mqtt-clients/{clientName}`
  - `GET|POST /api/iot-gateway/mqtt-clients/{clientName}/iot-items`
  - `POST /api/iot-gateway/mqtt-clients/cycle?name=...&brokerUrl=...&topic=...&rateMs=...` (`publishType = 0`)
  - `POST /api/iot-gateway/mqtt-clients/onchange?name=...&brokerUrl=...&topic=...` (`publishType = 1`)
- **REST Servers (`RestServerController`, `RestServerService`, `KepwareConfigClient`):**
  - `GET|POST /api/iot-gateway/rest-servers`
  - `GET|DELETE /api/iot-gateway/rest-servers/{serverName}`

### 5. MQTT Telemetry Ingestion & Persistence
- **Components:** `MqttProperties`, `MqttInboundConfig`, `MqttMessageHandler`, `KepwareTelemetryService`, `TelemetryPersistenceService`
- Subscribes to `iotgateway/#` via `mqttInputChannel` (`@ServiceActivator`), processes `iotgateway/cycle` and `iotgateway/onchange` payloads (`KepwareMessage` / `KepwareTagValue`), persists `SignalReadingEntity` rows to PostgreSQL (`signal_reading`), and triggers `AlertEvaluationService.evaluate(signalId)`.

### 6. OPC-UA Integration & Asset Control (Eclipse Milo)
- **Components:** `OpcUaConfig`, `OpcUaClientService`, `AssetOpcUaService`, `OpcUaController`, `AssetOpcUaController`
- **Direct Tag Read/Write (`/api/opcua`):**
  - `GET /api/opcua/read?nodeId=...`
  - `POST /api/opcua/write` (`WriteTagRequest`: supports `BOOLEAN`, `WORD`/`UINT16`, `INT16`/`SHORT`, `INT32`/`INTEGER`/`INT`, `INT64`/`LONG`, `FLOAT`, `DOUBLE`, `STRING`, plus read-back verification)
- **Asset Enable/Disable (`/api/assets/{assetCode}/opcua/enabled`):**
  - `PUT /api/assets/{assetCode}/opcua/enabled` (`AssetEnableRequest` -> `AssetEnableResponse` with `CONFIRMED` / `READ_BACK_MISMATCH`)
  - `GET /api/assets/{assetCode}/opcua/enabled?nodeId=...` (`READ_COMPLETED`)

### 7. CSV Export & Dynamic MVEL Filtering
- **Endpoint:** `POST /api/signal-readings/export/csv` (`SignalReadingExportController`)
- **Services:** `SignalReadingCsvExportService`, `MvelSignalFilterService`, `SignalReadingRepository.findExportBatch`
- Streams results directly to `StreamingResponseBody` using keyset pagination (`BATCH_SIZE = 5_000`), UTF-8 BOM, and CSV formula-injection escaping (`safeText`).
- **CSV Header:**
  ```csv
  ID,SIGNAL_ID,MESSAGE_ID,SOURCE_TIMESTAMP,RECEIVED_AT,VALUE_TEXT,VALUE_NUMERIC,QUALITY,MQTT_TOPIC,RAW_PAYLOAD,BATCH_ID,PUBLISH_MODE
  ```
- **MVEL Filter Variables:** `id`, `signalId`, `messageId`, `sourceTimestamp`, `receivedAt`, `valueText`, `valueNumeric`, `quality`, `mqttTopic`, `rawPayload`, `batchId`, `publishMode`.
- **Example Filter Expression:**
  ```java
  valueNumeric != null && valueNumeric > 80 && quality == "GOOD"
  ```

### 8. Alert Rules & MVEL Alert Engine
- **Rule Management (`/api/alert-rules`):** `AssetAlertRuleController`, `AlertRuleService`, `AlertRuleEntity`, `AlertConditionEntity`
  - `POST /api/alert-rules`, `PUT /api/alert-rules/{ruleId}`, `DELETE /api/alert-rules/{ruleId}`, `GET /api/alert-rules/{ruleId}`
  - **Logic (`AlertConditionLogic`):** `ALL`, `ANY`
  - **Operators (`AlertConditionOperator`):** `EQ`, `NE`, `GT`, `GTE`, `LT`, `LTE`, `BETWEEN`, `CONTAINS`, `STARTS_WITH`, `ENDS_WITH`, `IS_NULL`, `IS_NOT_NULL`
  - **Severities (`AlertSeverity`):** `INFO`, `WARNING`, `CRITICAL`
- **Rule Evaluation:** `AlertEvaluationService` + `AlertConditionMvelService` (evaluates enabled rules on incoming telemetry, enforces `cooldownSeconds`, stores `AlertEntity` snapshots in PostgreSQL)
- **Alert Lifecycle (`/api/alerts`):** `AlertController`, `AlertService`, `AlertEntity`, `AlertStatus` (`OPEN`, `ACKNOWLEDGED`, `RESOLVED`)
  - `GET /api/alerts` (optional `?status=...`), `GET /api/alerts/{alertId}`, `PUT /api/alerts/{alertId}/acknowledge`, `PUT /api/alerts/{alertId}/resolve`

### 9. Local Caching, Retry, Error Handling & Structured Logging
- **Local Caching:** `CacheConfig` (Caffeine: `maximumSize=10_000`, `expireAfterAccess=10m`, `recordStats()`), `CacheNames` (`channels`, `channelList`, `devices`, `deviceList`), `CacheKeys`
- **HTTP Retry:** `KepwareRetryProperties`, `KepwareHttpRetryStrategy` (retries HTTP `429`, `502`, `503`, `504` and transient `ConnectException`/`SocketException` on idempotent methods `GET`, `HEAD`, `OPTIONS`, `PUT`, `DELETE`), wired in `RestClientConfig`
- **Error Handling & Logging:** `RequestIdFilter` (`X-Request-ID` MDC + `HTTP_ACCESS` structured logs), `HandleError`, `KepwareApiException`, `GlobalExceptionHandler` (RFC 7807 `ProblemDetail`)

---

## Architecture

```text
                     +-------------------------+
                     | External Systems / APIs |
                     +-----------+-------------+
                                 |
                                 ▼
                    +--------------------------+
                    | Spring Boot Application  |
                    +-------------+------------+
                                  |
             +--------------------+--------------------+
             |                    |                    |
             ▼                    ▼                    ▼
      +--------------+     +--------------+     +--------------+
      | Kepware REST |     | OPC-UA Client|     | MQTT Inbound |
      | API          |     | Eclipse Milo |     | Subscriber   |
      +------+-------+     +------+-------+     +------+-------+
             |                    |                    |
             +--------------------+--------------------+
                                  |
                                  ▼
                     +-------------------------+
                     |     Kepware ServerEX    |
                     +-------------+-----------+
                                   |
                                   ▼
                      +-----------------------+
                      | PostgreSQL Database   |
                      +-----------------------+
```

---

## Application Startup

```bash
mvn spring-boot:run
```

Or build and run:

```bash
mvn clean package
java -jar target/demo-kepware-0.0.1-SNAPSHOT.jar
```

Default port: `8080`.

---

## Technology Stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.2 |
| Database & Migrations | PostgreSQL, Spring Data JPA, Flyway (`V1`–`V5`) |
| Messaging | Spring Integration MQTT, Eclipse Paho (`1.2.5`) |
| OPC-UA Client | Eclipse Milo (`1.1.6`) |
| Cache | Spring Cache + Caffeine |
| Expression Engine | MVEL2 (`2.5.2.Final`) |
| CSV Processing | Apache Commons CSV (`1.14.1`) |
| HTTP Client | Apache HttpClient 5 + Spring `RestClient` |
| Build Tool | Maven |
| Industrial Gateway | Kepware ServerEX |
