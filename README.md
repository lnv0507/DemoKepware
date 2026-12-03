# Demo Kepware Integration Project

## Overview

This project is a Spring Boot application that integrates with:

- Kepware Configuration REST API
- Kepware IoT Gateway (MQTT)
- Kepware OPC-UA Server
- PostgreSQL Database

The application serves as an Industrial IoT middleware platform for automated provisioning, telemetry collection, asset management, OPC-UA communication, MQTT integration, and rule-based alert processing.

The platform enables external systems to manage Kepware Channels, Devices, Signal Groups, Signals, Assets, MQTT Clients, REST Servers, OPC-UA operations, telemetry storage, and alert rules through a unified REST API layer.

---

# Source Code Structure

```text
src
└── main
    ├── java
    │   └── com.udc.demo
    │       ├── DemoKepwareApplication.java
    │
    │       ├── cache
    │       │   ├── CacheConfig.java
    │       │   ├── CacheKeys.java
    │       │   └── CacheNames.java
    │
    │       ├── config
    │       │   ├── KepwareConfigClient.java
    │       │   ├── KepwareHttpRetryStrategy.java
    │       │   ├── KepwareRetryProperties.java
    │       │   ├── MqttInboundConfig.java
    │       │   ├── MqttMessageHandler.java
    │       │   ├── MqttProperties.java
    │       │   ├── OpcUaConfig.java
    │       │   └── RestClientConfig.java
    │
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
    │
    │       ├── dto
    │       │   ├── alert
    │       │   ├── mqtt
    │       │   ├── AssetRequest.java
    │       │   ├── AssetEnableRequest.java
    │       │   ├── AssetEnableResponse.java
    │       │   ├── CreateChannelRequest.java
    │       │   ├── CreateDeviceRequest.java
    │       │   ├── CreateSignalRequest.java
    │       │   ├── CreateTagGroupRequest.java
    │       │   ├── CreateMqttClientRequest.java
    │       │   ├── CreateMqttIotItemRequest.java
    │       │   ├── CreateRestServerRequest.java
    │       │   ├── SignalReadingExportRequest.java
    │       │   ├── SignalReadingExportResult.java
    │       │   ├── SignalReadingExportRow.java
    │       │   ├── WriteTagRequest.java
    │       │   ├── UpdateChannelRequest.java
    │       │   ├── UpdateDeviceRequest.java
    │       │   └── UpdateKepwareResourceRequest.java
    │
    │       ├── entity
    │       │   ├── ChannelEntity.java
    │       │   ├── DeviceEntity.java
    │       │   ├── SignalGroupEntity.java
    │       │   ├── SignalMasterEntity.java
    │       │   ├── SignalReadingEntity.java
    │       │   ├── AlertEntity.java
    │       │   ├── AlertRuleEntity.java
    │       │   └── AlertConditionEntity.java
    │
    │       ├── enums
    │       │   ├── AlertConditionLogic.java
    │       │   ├── AlertConditionOperator.java
    │       │   ├── AlertSeverity.java
    │       │   └── AlertStatus.java
    │
    │       ├── repository
    │       │   ├── ChannelRepository.java
    │       │   ├── DeviceRepository.java
    │       │   ├── SignalGroupRepository.java
    │       │   ├── SignalMasterRepository.java
    │       │   └── SignalReadingRepository.java
    │
    │       ├── service
    │       │   ├── AssetService.java
    │       │   ├── AssetOpcUaService.java
    │       │   ├── ChannelService.java
    │       │   ├── DeviceService.java
    │       │   ├── SignalService.java
    │       │   ├── SignalGroupService.java
    │       │   ├── TagGroupService.java
    │       │   ├── MqttClientService.java
    │       │   ├── RestServersService.java
    │       │   ├── OpcUaClientService.java
    │       │   ├── KepwareTelemetryService.java
    │       │   ├── LatestSignalValueService.java
    │       │   ├── TelemetryPersistenceService.java
    │       │   ├── SignalReadingCsvExportService.java
    │       │   └── MvelSignalFilterService.java
    │
    │       ├── logging
    │       │   └── RequestIdFilter.java
    │
    │       └── exception
    │           ├── GlobalExceptionHandler.java
    │           ├── HandleError.java
    │           └── KepwareApiException.java
    │
    └── resources
        └── application.properties
```

---

# Project Objectives

The project implements a complete Industrial IoT integration platform around Kepware ServerEX.

Main capabilities include:

- Kepware Configuration Management
- MQTT Client Management
- MQTT Telemetry Processing
- OPC-UA Integration
- Asset Management
- Signal Data Persistence
- Dynamic Rule Evaluation
- Alert Management
- CSV Data Export
- Local Caching
- Retry Mechanism for Kepware APIs

---

# Channel Management

Manage Kepware communication channels.

### Features

- Create Channel
- Get All Channels
- Get Channel Detail
- Update Channel
- Delete Channel

### Endpoint

```http
/api/channels
```

---

# Device Management

Manage Kepware devices under a channel.

### Features

- Create Device
- List Devices
- Get Device Detail
- Update Device
- Delete Device

### Endpoint

```http
/api/channels/{channelName}/devices
```

---

# Signal Group Management

Manage Kepware Signal Groups (Tag Groups).

### Features

- Create Signal Group
- Get Signal Groups
- Get Signal Group Detail
- Update Signal Group
- Delete Signal Group

### Endpoint

```http
/api/channels/{channelName}/devices/{deviceName}/signal-groups
```

---

# Signal Management

Manage Kepware Signals (Tags).

Supports:

- Device-level tags
- Signal Group tags

### Features

- Create Signal
- Get Signal Detail
- List Signals
- Update Signal
- Delete Signal

### Endpoints

```http
/api/channels/{channelName}/devices/{deviceName}/signals
```

```http
/api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals
```

---

# Asset Management

Assets represent industrial equipment logically mapped to Kepware signals.

### Features

- Create Asset
- Update Asset
- Enable Asset
- Disable Asset
- Associate Signals to Assets
- Manage Asset Metadata

### Example Endpoints

```http
/api/assets
```

```http
/api/assets/{assetCode}
```

```http
/api/assets/{assetCode}/enable
```

---

# OPC-UA Integration

Supports direct communication with Kepware OPC-UA Server using Eclipse Milo.

### Features

- Connect to OPC-UA Server
- Read Tag Values
- Read Multiple Tags
- Write Boolean Tags
- Write Numeric Tags
- Enable/Disable Assets Through OPC-UA
- Asset Control Operations

### Components

```text
OpcUaConfig
OpcUaClientService
AssetOpcUaService
OpcUaController
```

### Example Endpoint

```http
/api/opcua
```

---

# MQTT Integration

Integrates with Kepware IoT Gateway MQTT Agent.

### Features

#### MQTT Client Management

- Create MQTT Client
- Get MQTT Client
- List MQTT Clients
- Delete MQTT Client

#### MQTT Telemetry Processing

- Subscribe to MQTT Topics
- Receive Telemetry Messages
- Process Incoming Payloads
- Route Signals To Assets
- Persist Telemetry Data

### Endpoint

```http
/api/iot-gateway/mqtt-clients
```

---

# MQTT Publish Modes

Supported IoT Gateway publish modes:

| Value | Mode |
|---------|---------|
| 0 | Cycle (Interval Based) |
| 1 | On Data Change |

Configured using:

```json
"iot_gateway.AGENTTYPES_PUBLISH_TYPE"
```

---

# REST Server Integration

Manage REST Servers configured in Kepware IoT Gateway.

### Features

- Create REST Server
- Get REST Servers
- Delete REST Server
- Configure HTTP Delivery Targets

### Endpoint

```http
/api/iot-gateway/rest-servers
```

---

# Telemetry Processing

Incoming MQTT telemetry is processed and converted into signal records.

### Flow

```text
MQTT Message
      │
      ▼
KepwareTelemetryService
      │
      ▼
TelemetryPersistenceService
      │
      ▼
PostgreSQL Database
```

### Services

```text
KepwareTelemetryService
LatestSignalValueService
TelemetryPersistenceService
```

---

# Signal Data Persistence

Historical signal data is stored in PostgreSQL for analytics and reporting.

### Entities

```text
SignalMasterEntity
SignalReadingEntity
```

### Features

- Persist Signal Values
- Store Historical Data
- Query Latest Values
- Support Trend Analysis
- Support CSV Export

---

# Signal Export

Export telemetry history into CSV files.

### Features

- Export Signal Reading Data
- Time Range Filtering
- Large Dataset Processing
- Dynamic Signal Filtering

### Endpoint

```http
/api/export/signals
```

### Sample Output

```csv
assetCode,signal,timestamp,value
PLC1,TEMP,2026-12-01T10:00:00Z,35.2
PLC1,PRESSURE,2026-12-01T10:01:00Z,8.4
```

---

# Dynamic Signal Filtering

Uses MVEL expression engine to apply runtime filtering conditions.

### Features

- Runtime Expressions
- Dynamic Business Rules
- Signal-Based Filtering
- Export Data Filtering

### Example

```java
value > 50 && quality == "GOOD"
```

### Service

```text
MvelSignalFilterService
```

---

# Alert Management

Rule-based alert engine for industrial monitoring.

### Capabilities

- Create Alert Rules
- Update Alert Rules
- Delete Alert Rules
- Evaluate Signal Conditions
- Store Alert History
- Manage Alert Status

### Supported Logic

```text
AND
OR
```

### Supported Operators

```text
=
!=
>
>=
<
<=
```

### Entities

```text
AlertRuleEntity
AlertConditionEntity
AlertEntity
```

### Enums

```text
AlertSeverity
AlertStatus
AlertConditionLogic
AlertConditionOperator
```

---

# Local Caching

Improve performance by caching frequently accessed metadata.

### Cached Data

- Channel Metadata
- Device Metadata
- Signal Metadata
- Asset Metadata

### Components

```text
CacheConfig
CacheNames
CacheKeys
```

---

# Retry Mechanism

Provides resiliency when communicating with Kepware REST APIs.

### Features

- Automatic Retry
- Configurable Retry Count
- Exponential Backoff
- Temporary Failure Recovery

### Components

```text
KepwareHttpRetryStrategy
KepwareRetryProperties
```

---

# Architecture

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
      | Kepware REST |     | OPC-UA Client|     | MQTT Client  |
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

# Configuration Layer

## RestClientConfig

Provides:

- HTTP Client Configuration
- SSL Trust-All Support
- Basic Authentication
- Default Request Headers

## KepwareConfigClient

Provides:

- Kepware REST Communication
- Resource Provisioning
- Configuration Management

## OpcUaConfig

Provides:

- OPC-UA Client Configuration
- Connection Parameters

## MQTT Configuration

Components:

```text
MqttInboundConfig
MqttMessageHandler
MqttProperties
```

Responsible for:

- MQTT Connections
- Topic Subscription
- Message Processing

---

# Error Handling

Global exception handling is implemented through:

```text
GlobalExceptionHandler
HandleError
KepwareApiException
```

### Responsibilities

- Capture HTTP Errors
- Handle Validation Failures
- Translate Kepware API Errors
- Standardize API Responses
- Log Diagnostic Information

---

# Application Startup

Run application:

```bash
mvn spring-boot:run
```

Or build and run:

```bash
mvn clean package

java -jar target/demoKepware.jar
```

Default port:

```text
8080
```

---

# Technology Stack

| Component | Technology |
|------------|------------|
| Language | Java 17+ |
| Framework | Spring Boot |
| Database | PostgreSQL |
| Messaging | MQTT |
| OPC-UA Client | Eclipse Milo |
| Cache | Spring Cache |
| Expression Engine | MVEL |
| Build Tool | Maven |
| Industrial Gateway | Kepware ServerEX |

---

# Summary

This project provides a complete Industrial IoT middleware platform built on Spring Boot. It integrates Kepware Configuration APIs, OPC-UA communication, MQTT telemetry ingestion, PostgreSQL persistence, asset management, signal export, alert processing, dynamic MVEL-based filtering, caching, and automatic retry mechanisms.

The platform allows organizations to automate provisioning, telemetry collection, remote asset control, industrial monitoring, and alert management without requiring manual configuration inside Kepware ServerEX, making it suitable for scalable Industry 4.0 and IIoT deployments.