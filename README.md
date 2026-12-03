# Demo Kepware Integration Project

## Overview

This project is a Spring Boot application designed to integrate with the Kepware Configuration REST API. The system provides REST endpoints for managing Kepware resources such as Channels, Devices, Signal Groups (Tag Groups), Signals (Tags), and IoT Gateway MQTT Clients.

The application acts as a middleware layer between external systems and Kepware ServerEX, enabling automated provisioning and configuration of industrial devices and IoT communication.

---

## Source Code Structure

```
src
└── main
    ├── java
    │   └── com.udc.demo
    │       ├── DemoKepwareApplication.java
    │       │
    │       ├── config
    │       │   ├── RestClientConfig.java
    │       │   └── KepwareConfigClient.java
    │       │
    │       ├── controller
    │       │   ├── ChannelController.java
    │       │   ├── DeviceController.java
    │       │   ├── TagGroupController.java
    │       │   ├── SignalController.java
    │       │   └── MqttClientController.java
    │       │
    │       ├── service
    │       │   ├── ChannelService.java
    │       │   ├── DeviceService.java
    │       │   ├── TagGroupService.java
    │       │   ├── SignalService.java
    │       │   └── MqttClientService.java
    │       │
    │       ├── dto
    │       │   ├── CreateChannelRequest.java
    │       │   ├── CreateDeviceRequest.java
    │       │   ├── CreateTagGroupRequest.java
    │       │   ├── CreateSignalRequest.java
    │       │   ├── CreateMqttClientRequest.java
    │       │   ├── CreateMqttIotItemRequest.java
    │       │   ├── UpdateChannelRequest.java
    │       │   ├── UpdateDeviceRequest.java
    │       │   └── UpdateKepwareResourceRequest.java
    │       │
    │       └── exception
    │           ├── HandleError.java
    │           └── KepwareApiException.java
    │
    └── resources
        └── application.properties
```
--------

## Project Objectives

The project implements the following Kepware management capabilities:

### 1. Channel Management

CRUD operations for Kepware Channels.

Features:
- Create Channel
- Get All Channels
- Get Channel Detail
- Update Channel
- Delete Channel

Endpoint:

```http
/api/channels
```

---

### 2. Device Management

CRUD operations for Devices under a Channel.

Features:
- Create Device
- Get Devices
- Get Device Detail
- Update Device
- Delete Device

Endpoint:

```http
/api/channels/{channelName}/devices
```

---

### 3. Signal Group Management

Manage Kepware Tag Groups.

Features:
- Create Signal Group
- Get Signal Groups
- Get Signal Group Detail
- Update Signal Group
- Delete Signal Group

Endpoint:

```http
/api/channels/{channelName}/devices/{deviceName}/signal-groups
```

---

### 4. Signal Management

Manage Kepware Tags (Signals).

Supports:

- Tags directly under Device
- Tags inside Tag Groups

Features:

- Create Signal
- Get Signals
- Get Signal Detail
- Update Signal
- Delete Signal

Endpoints:

```http
/api/channels/{channelName}/devices/{deviceName}/signals

/api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals
```

---

### 5. IoT Gateway MQTT Integration

Manage MQTT Clients configured under Kepware IoT Gateway.

Features:

- Create MQTT Client
- List MQTT Clients
- Get MQTT Client
- Delete MQTT Client
- Create IoT Items
- Get IoT Items

Endpoint:

```http
/api/iot-gateway/mqtt-clients
```

---

## Architecture

```text
Controller Layer
      │
      ▼
Service Layer
      │
      ▼
Kepware REST API Client
      │
      ▼
Kepware ServerEX
```
---

### Configuration Layer

#### RestClientConfig

Provides:

- SSL Trust-All support
- Basic Authentication
- Default request headers
- HttpClient configuration

---

## Data Transfer Objects (DTO)

Implemented DTOs:

### Channel
- CreateChannelRequest
- UpdateChannelRequest

### Device
- CreateDeviceRequest
- UpdateDeviceRequest

### Signal Group
- CreateTagGroupRequest
- UpdateKepwareResourceRequest

### Signal
- CreateSignalRequest
- UpdateKepwareResourceRequest

### MQTT
- CreateMqttClientRequest
- CreateMqttIotItemRequest

---

## Error Handling

### HandleError

Custom error handler intercepts Kepware API failures.

Responsibilities:

- Capture HTTP status
- Read response body
- Throw business exceptions

### KepwareApiException

Contains:

- HTTP Status Code
- Error Message
- Kepware Response Body

This ensures detailed diagnostics for all Kepware API failures.

---

### MQTT Publish Modes

Supported modes:

| Value | Mode |
|---------|---------|
| 0 | Cycle / Interval |
| 1 | On Data Change |

Configured using:

```json
"iot_gateway.AGENTTYPES_PUBLISH_TYPE"
```

---

## Application Startup

Run application:

```bash
mvn spring-boot:run
```

Or:

```bash
mvn clean package
java -jar target/demoKepware.jar
```

Default port:

```text
8080
```

---

## Summary

This project provides a complete middleware solution for Kepware Configuration Management. It exposes REST APIs for Channel, Device, Signal Group, Signal, and MQTT Client administration while handling Kepware-specific requirements such as authentication, SSL configuration, PROJECT_ID management, and IoT Gateway integration.

The solution supports industrial automation use cases where assets, PLCs, signals, and MQTT communications must be provisioned automatically through software without manual configuration inside Kepware ServerEX.