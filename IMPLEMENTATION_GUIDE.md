# Tài liệu Hướng dẫn Implement — `demoKepware`

---

## 1. Kepware Channel Management *(Req 1 & 5)*

### Thành phần
- `ChannelController` (`src/main/java/com/udc/demo/controller/ChannelController.java`)
- `ChannelService` (`src/main/java/com/udc/demo/service/ChannelService.java`)
- `ChannelEntity` (`src/main/java/com/udc/demo/entity/ChannelEntity.java`)
- `ChannelRepository` (`src/main/java/com/udc/demo/repository/ChannelRepository.java`)
- `CreateChannelRequest` (`src/main/java/com/udc/demo/dto/CreateChannelRequest.java`)
- `UpdateKepwareResourceRequest` (`src/main/java/com/udc/demo/dto/UpdateKepwareResourceRequest.java`)

### Endpoints
- `GET /api/channels` — Lấy danh sách channel từ PostgreSQL (`ChannelRepository.findAllByOrderByNameAsc()`, có `@Cacheable`).
- `GET /api/channels/{channelName}` — Lấy chi tiết channel từ PostgreSQL (`@Cacheable`).
- `POST /api/channels` — Tạo channel trên Kepware rồi lưu `ChannelEntity`.
- `PUT /api/channels/{channelName}` — Cập nhật channel trên Kepware và đồng bộ `ChannelEntity`.
- `DELETE /api/channels/{channelName}` — Xóa channel trên Kepware rồi xóa `ChannelEntity`.

### Cách implement
`ChannelController` nhận request và chuyển xuống `ChannelService`. `ChannelService` sử dụng trực tiếp bean `RestClient kepwareRestClient` (kết hợp `HandleError`) để gọi Kepware Configuration API tại `/config/v1/project/channels` qua HTTPS:

```text
Client
  -> ChannelController (/api/channels)
  -> ChannelService
  -> RestClient (kepwareRestClient) + HandleError
  -> Kepware Configuration API (/config/v1/project/channels)
  -> ChannelRepository (PostgreSQL: channel_master)
```

- `CreateChannelRequest` map các thuộc tính Kepware (`common.ALLTYPES_NAME`, `servermain.MULTIPLE_TYPES_DEVICE_DRIVER`, `common.ALLTYPES_DESCRIPTION`) và cho phép thêm thuộc tính mở rộng qua `@JsonAnySetter` / `@JsonAnyGetter`.
- `UpdateKepwareResourceRequest` gom các thuộc tính động cần cập nhật vào `Map<String, Object> properties`.
- Khi `updateChannel`, `ChannelService` gọi `GET` tới Kepware để lấy `PROJECT_ID` hiện tại, kiểm tra danh sách key hợp lệ (`common.ALLTYPES_NAME`, `common.ALLTYPES_DESCRIPTION`, `servermain.MULTIPLE_TYPES_CHANNEL_DRIVER`, chặn sửa `PROJECT_ID`), sau đó gọi `PUT` với `PROJECT_ID` và cập nhật `ChannelEntity`.

### Luồng tạo channel
```text
POST /api/channels
  -> @Validated CreateChannelRequest
  -> Kiểm tra channelRepository.existsByName(name)
  -> Serialize JSON -> POST /config/v1/project/channels
  -> Kepware trả về PROJECT_ID
  -> Lưu ChannelEntity (syncStatus = "SYNCED") vào channel_master
  -> Trả HTTP 201 Created
```

Các lỗi HTTP từ Kepware được `HandleError` chuyển thành `KepwareApiException` và được `GlobalExceptionHandler` chuẩn hóa thành RFC 7807 `ProblemDetail`.

---

## 2. Kepware Device / Asset Provisioning *(Req 2 & 6)*

### Thành phần
- `AssetController` (`src/main/java/com/udc/demo/controller/AssetController.java`)
- `AssetService` (`src/main/java/com/udc/demo/service/AssetService.java`)
- `DeviceController` (`src/main/java/com/udc/demo/controller/DeviceController.java`)
- `DeviceService` (`src/main/java/com/udc/demo/service/DeviceService.java`)
- `DeviceEntity` (`src/main/java/com/udc/demo/entity/DeviceEntity.java`)
- `DeviceRepository` (`src/main/java/com/udc/demo/repository/DeviceRepository.java`)
- `AssetRequest`, `CreateDeviceRequest`, `UpdateKepwareResourceRequest`, `DeviceResponse`

### Endpoints
- `POST /api/assets` — Đăng ký asset mới (tạo Modbus TCP/IP device qua `AssetService` -> `DeviceService`).
- `PUT /api/assets/{assetCode}` — Cập nhật mô tả và IP của asset.
- `DELETE /api/assets/{channelName}/{assetCode}` — Xóa asset.
- `GET /api/channels/{channelName}/devices` — Danh sách device theo channel.
- `GET /api/channels/{channelName}/devices/{deviceName}` — Chi tiết device.
- `POST /api/channels/{channelName}/devices` — Tạo device trực tiếp (có thể kèm danh sách `tags`).
- `PUT /api/channels/{channelName}/devices/{deviceName}` — Cập nhật thuộc tính device và bổ sung tags mới nếu có.
- `DELETE /api/channels/{channelName}/devices/{deviceName}` — Xóa device.

### Cách implement
`AssetService` đóng vai trò lớp facade cho thiết bị Modbus TCP/IP:
- `registerAsset` chuyển `AssetRequest` (`channelName`, `assetCode`, `description`, `ipAddress`, `tags`) thành `CreateDeviceRequest` với driver `"Modbus TCP/IP Ethernet"`, `model = 0`, `deviceIdString = "<" + ipAddress + ">.1"`, `scanRateMs = 1000`, `connectionTimeoutSeconds = 3`, `requestTimeoutMilliseconds = 3000`, `retryAttempts = 3`.
- `updateAsset` tạo `UpdateKepwareResourceRequest` với `common.ALLTYPES_DESCRIPTION` và `servermain.DEVICE_ID_STRING`.

`DeviceEntity` (`device_master`) lưu thông tin đồng bộ giữa asset/device và Kepware:
- `id`, `channelName`, `name`, `description`, `driver`, `model`, `deviceIdString`
- `scanRateMs`, `connectionTimeoutSeconds`, `requestTimeoutMilliseconds`, `retryAttempts`
- `kepwareProjectId`, `syncStatus`, `syncError`, `createdAt`, `updatedAt`
- Quan hệ `@OneToMany` tới `SignalMasterEntity` (`signals`).

### Luồng xử lý
**Register Asset:**
```text
POST /api/assets
  -> AssetController -> AssetService.registerAsset
  -> Build CreateDeviceRequest (Modbus TCP/IP Ethernet)
  -> DeviceService.createDevice(channelName, request)
  -> Kiểm tra trùng trong DeviceRepository
  -> POST /config/v1/project/channels/{channelName}/devices
  -> Lưu DeviceEntity (+ SignalMasterEntity nếu request.getTags() != null)
  -> Trả DeviceResponse (HTTP 201)
```

**Delete Asset / Device:**
```text
DELETE /api/assets/{channelName}/{assetCode}
  -> DeviceService.deleteDevice
  -> DELETE /config/v1/project/channels/{channelName}/devices/{deviceName}
  -> signalMasterRepository.deleteAll(findByDeviceId(...))
  -> deviceRepository.delete(entity)
```

---

## 3. Kepware Group Signal / Signal Management theo Asset *(Req 3 & 7)*

### Thành phần
- **Kepware Tag Groups:** `TagGroupController`, `TagGroupService`, `CreateTagGroupRequest`, `UpdateKepwareResourceRequest`
- **DB Signal Groups:** `SignalGroupController`, `SignalGroupService`, `SignalGroupEntity`, `SignalGroupRepository`, `SignalGroupRequest`
- **Signals (Tags):** `SignalController`, `SignalService`, `SignalMasterEntity`, `SignalMasterRepository`, `CreateSignalRequest`, `UpdateKepwareResourceRequest`

### Endpoints
- **Kepware Tag Groups (`TagGroupController`):**
  - `GET /api/channels/{channelName}/devices/{deviceName}/signal-groups`
  - `GET /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}`
  - `POST /api/channels/{channelName}/devices/{deviceName}/signal-groups`
  - `PUT /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}`
  - `DELETE /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}`
- **DB Signal Groups (`SignalGroupController`):**
  - `POST /api/assets/{channelName}/{deviceName}/groups`
  - `GET /api/assets/{channelName}/{deviceName}/groups`
  - `PUT /api/assets/{channelName}/{deviceName}/groups/{groupName}`
  - `DELETE /api/assets/{channelName}/{deviceName}/groups/{groupName}`
- **Signals (`SignalController`):**
  - `GET /api/channels/{channelName}/devices/{deviceName}/signals`
  - `POST /api/channels/{channelName}/devices/{deviceName}/signals`
  - `GET /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals`
  - `GET /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals/{signalName}`
  - `POST /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals`
  - `PUT /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals/{signalName}`
  - `DELETE /api/channels/{channelName}/devices/{deviceName}/signal-groups/{groupName}/signals/{signalName}`

### Cách implement
Hệ thống hiện tách quản lý group và signal qua các service sau:
- `TagGroupService`: proxy CRUD trực tiếp tới Kepware path `/config/v1/project/channels/{channelName}/devices/{deviceName}/tag_groups` (và chặn cập nhật các thuộc tính read-only như `PROJECT_ID`, `TAGGROUP_LOCAL_TAG_COUNT`, `TAGGROUP_TOTAL_TAG_COUNT`, `TAGGROUP_AUTOGENERATED`).
- `SignalGroupService`: tìm `DeviceEntity` theo `(channelName, deviceName)`, lưu `SignalGroupEntity` vào bảng `signal_group_master`. Nếu `request.getSignals()` có dữ liệu, gọi `signalService.createSignalAndMaster(device, signal)`.
- `SignalService`:
  - Các hàm `getSignals`, `getSignal`, `updateSignal`, `deleteSignal` build URI Kepware động qua `buildSignalsUri`: nếu có `groupName` thì trỏ tới `.../tag_groups/{groupName}/tags`, ngược lại trỏ tới `.../tags`.
  - `createSignalAndMaster(device, request)` tạo tag trên Kepware rồi lưu metadata vào `SignalMasterEntity` (`signal_master`) với `tagPath = channelName + "." + deviceName + "." + signalName`.

> **Lưu ý trong code hiện tại:**
> 1. `SignalService.createSignal(...)` đang truyền `null` thay vì `groupName` vào `buildSignalsUri`, nên khi tạo tag qua `POST .../signal-groups/{groupName}/signals` tag sẽ được gửi vào `.../tags` ở cấp device.
> 2. `SignalGroupService` chỉ thao tác bảng `signal_group_master` trong PostgreSQL, chưa gọi `TagGroupService` sang Kepware.

---

## 4. Cấu hình IoT Gateway (MQTT Clients Cycle / OnChange & REST Servers) *(Req 4 & 8)*

### Thành phần
- `MqttClientController` (`/api/iot-gateway/mqtt-clients`)
- `MqttClientService` (`src/main/java/com/udc/demo/service/MqttClientService.java`)
- `RestServerController` (`/api/iot-gateway/rest-servers`)
- `RestServerService` (`src/main/java/com/udc/demo/service/RestServerService.java`)
- `KepwareConfigClient` (`src/main/java/com/udc/demo/config/KepwareConfigClient.java`)
- `CreateMqttClientRequest`, `CreateMqttIotItemRequest`, `CreateRestServerRequest`

### Endpoints
- **MQTT Clients:**
  - `POST /api/iot-gateway/mqtt-clients` — Tạo MQTT Client cấu hình đầy đủ.
  - `POST /api/iot-gateway/mqtt-clients/cycle?name=...&brokerUrl=...&topic=...&rateMs=...` — Tạo nhanh MQTT Client mode Cycle.
  - `POST /api/iot-gateway/mqtt-clients/onchange?name=...&brokerUrl=...&topic=...` — Tạo nhanh MQTT Client mode OnChange.
  - `GET /api/iot-gateway/mqtt-clients`, `GET /api/iot-gateway/mqtt-clients/{clientName}`, `DELETE /api/iot-gateway/mqtt-clients/{clientName}`.
  - `POST /api/iot-gateway/mqtt-clients/{clientName}/iot-items`, `GET /api/iot-gateway/mqtt-clients/{clientName}/iot-items` — Gắn và xem các tag (`iot_gateway.IOT_ITEM_SERVER_TAG`) cần publish.
- **REST Servers:**
  - `POST /api/iot-gateway/rest-servers`, `GET /api/iot-gateway/rest-servers`, `GET /api/iot-gateway/rest-servers/{serverName}`, `DELETE /api/iot-gateway/rest-servers/{serverName}`.

### Cách implement
`MqttClientService` và `RestServerService` serialize DTO bằng `ObjectMapper` và gọi `KepwareConfigClient` tới `/config/v1/project/_iot_gateway/mqtt_clients` và `/config/v1/project/_iot_gateway/rest_servers`.

**Mode Cycle vs. Mode OnChange trong `CreateMqttClientRequest`:**
- `iot_gateway.AGENTTYPES_PUBLISH_TYPE = 0` (**Cycle / Interval**): đi kèm `iot_gateway.AGENTTYPES_RATE_MS` (mặc định `5000L`), Kepware publish định kỳ theo chu kỳ `rateMs`.
- `iot_gateway.AGENTTYPES_PUBLISH_TYPE = 1` (**On Change**): Kepware chỉ publish khi giá trị hoặc quality của tag thay đổi.
- `iot_gateway.AGENTTYPES_PUBLISH_FORMAT`: `0` = Wide, `1` = Narrow (mặc định `1`).

---

## 5. Subscribe MQTT Callback và xử lý Message *(Req 9)*

### Thành phần
- `MqttProperties` (`src/main/java/com/udc/demo/config/MqttProperties.java`)
- `MqttInboundConfig` (`src/main/java/com/udc/demo/config/MqttInboundConfig.java`)
- `MqttMessageHandler` (`src/main/java/com/udc/demo/config/MqttMessageHandler.java`)
- `KepwareTelemetryService` (`src/main/java/com/udc/demo/service/KepwareTelemetryService.java`)
- `TelemetryPersistenceService` (`src/main/java/com/udc/demo/service/TelemetryPersistenceService.java`)
- `KepwareMessage`, `KepwareTagValue`

### Cách implement
1. `MqttInboundConfig` tạo `MqttPahoClientFactory` (auto-reconnect, cleanSession, keepAlive=30s) và `MqttPahoMessageDrivenChannelAdapter` subscribe topic từ `mqtt.topic=iotgateway/#`, đẩy message vào `mqttInputChannel` (`DirectChannel`).
2. `MqttMessageHandler` lắng nghe bằng `@ServiceActivator(inputChannel = "mqttInputChannel")`, kiểm tra header `MqttHeaders.RECEIVED_TOPIC`:
   - Chỉ xử lý 2 topic: `iotgateway/cycle` và `iotgateway/onchange` (các topic khác log warning).
3. `KepwareTelemetryService.process(topic, rawPayload)` deserialize JSON thành `KepwareMessage` (`timestamp`, `mode`, `values: List<KepwareTagValue>`).
4. `TelemetryPersistenceService.saveTags(...)` xử lý từng `KepwareTagValue` (`id`, `v`, `q`, `t`) trong một transaction:
   - Tra cứu `SignalMasterEntity` theo `tagPath` (`tag.getId()`).
   - Tạo `SignalReadingEntity` với `messageId` (UUID), `sourceTimestamp` (`Instant.ofEpochMilli(tag.getT())`), `receivedAt`, `quality` (`GOOD`/`BAD`), `mqttTopic`, `rawPayload`, `batchId`, `publishMode` (`ON_CHANGE` nếu topic chứa `onchange`, ngược lại `CYCLE`), `valueText` và `valueNumeric` (nếu `v instanceof Number`).
   - Lưu vào `signal_reading` qua `SignalReadingRepository.save(reading)` và gọi `alertEvaluationService.evaluate(signalId)`.

```text
MQTT Broker (iotgateway/cycle | iotgateway/onchange)
  -> MqttInboundConfig (MqttPahoMessageDrivenChannelAdapter)
  -> mqttInputChannel (DirectChannel)
  -> MqttMessageHandler (@ServiceActivator)
  -> KepwareTelemetryService
  -> TelemetryPersistenceService
       ├─> SignalReadingRepository (PostgreSQL: signal_reading)
       └─> AlertEvaluationService.evaluate(signalId)
```

---

## 6. OPC-UA Read/Write bằng Eclipse Milo *(Req 10)*

### Thành phần
- `OpcUaConfig` (`src/main/java/com/udc/demo/config/OpcUaConfig.java`)
- `OpcUaController` (`src/main/java/com/udc/demo/controller/OpcUaController.java`)
- `OpcUaClientService` (`src/main/java/com/udc/demo/service/OpcUaClientService.java`)
- `WriteTagRequest` (`src/main/java/com/udc/demo/dto/WriteTagRequest.java`)

### Endpoints
- `GET /api/opcua/read?nodeId=...` — Đọc giá trị tag theo OPC-UA `nodeId`.
- `POST /api/opcua/write` — Ghi giá trị (`nodeId`, `value`, `dataType`) và trả về `readBackValue` cùng `status = "WRITE_COMPLETED"`.

### Cách implement
- `OpcUaConfig` khởi tạo bean `OpcUaClient` (khi `opcua.enabled=true`) kết nối tới `opcua.endpoint` (`opc.tcp://127.0.0.1:49320`) với `SecurityPolicy.None` / `MessageSecurityMode.None` và `UsernameProvider(username, password)`.
- `OpcUaClientService` (Eclipse Milo `1.1.6`):
  - `getVariableNode(nodeIdText)` gọi `opcUaClient.connect()`, parse `NodeId.parse(nodeIdText)` và lấy `UaVariableNode`.
  - `readTag` đọc `DataValue`, kiểm tra qua `validateReadResult` (bắt buộc `dataValue != null`, `statusCode.isGood()`, `value != null`).
  - `writeTag` chuyển `rawValue` sang kiểu Java/Milo tương ứng theo `dataType`:
    - `BOOLEAN`
    - `WORD`, `UINT16` (`Unsigned.ushort`)
    - `INT16`, `SHORT`
    - `INT32`, `INTEGER`, `INT`
    - `INT64`, `LONG`
    - `FLOAT`
    - `DOUBLE`
    - `STRING`
    - Hoặc giữ nguyên kiểu mặc định từ Jackson nếu `dataType` trống.
  - Ghi bằng `variableNode.writeValue(DataValue.valueOnly(new Variant(convertedValue)))`, sau đó đọc lại (`readValue()`) để xác nhận giá trị Kepware thực sự nhận.

---

## 7. Enable / Disable Asset qua OPC-UA *(Req 11)*

### Thành phần
- `AssetOpcUaController` (`src/main/java/com/udc/demo/controller/AssetOpcUaController.java`)
- `AssetOpcUaService` (`src/main/java/com/udc/demo/service/AssetOpcUaService.java`)
- `AssetEnableRequest`, `AssetEnableResponse`
- `OpcUaClientService`

### Endpoints
- `PUT /api/assets/{assetCode}/opcua/enabled` — Body `{ "nodeId": "...", "enabled": true|false }`.
- `GET /api/assets/{assetCode}/opcua/enabled?nodeId=...` — Đọc trạng thái Boolean hiện tại của tag enable.

### Cách implement
- `AssetOpcUaService.setEnabled(assetCode, nodeId, enabled)` kiểm tra đầu vào hợp lệ và gọi `opcUaClientService.writeBooleanTag(nodeId, enabled)` (ghi `BOOLEAN` và đọc lại).
- So sánh `enabled == readBackValue`:
  - Khớp -> `matched = true`, `status = "CONFIRMED"`
  - Lệch -> `matched = false`, `status = "READ_BACK_MISMATCH"`
- `AssetOpcUaService.getEnabledState(assetCode, nodeId)` gọi `opcUaClientService.readBooleanTag(nodeId)` và trả về `AssetEnableResponse` với `status = "READ_COMPLETED"`.

---

## 8. Local Cache *(Req 12)*

### Thành phần
- `CacheConfig` (`src/main/java/com/udc/demo/config/CacheConfig.java`)
- `CacheNames` (`src/main/java/com/udc/demo/cache/CacheNames.java`)
- `CacheKeys` (`src/main/java/com/udc/demo/cache/CacheKeys.java`)

### Cách implement
- `CacheConfig` bật `@EnableCaching` và khai báo `CaffeineCacheManager` với 4 cache: `channels`, `channelList`, `devices`, `deviceList`.
- Cấu hình Caffeine: `maximumSize(10_000)`, `expireAfterAccess(Duration.ofMinutes(10))`, `recordStats()`.
- `CacheKeys` chuẩn hóa key dạng lowercase trim:
  - `channel(channelName)` -> `<channelName>`
  - `device(channelName, deviceName)` -> `<channelName>::<deviceName>`
- `ChannelService.getChannels()` dùng `@Cacheable(cacheNames = CacheNames.CHANNEL_LIST, key = "'all'", sync = true)` và `getChannel(channelName)` dùng `@Cacheable(cacheNames = CacheNames.CHANNELS, ...)`.

> **Lưu ý / Khoảng trống trong code hiện tại:**
> - Các thao tác `create*`, `update*`, `delete*` ở `ChannelService` và `DeviceService` chưa gắn `@CacheEvict` để xóa cache khi dữ liệu thay đổi.
> - `DeviceService.getDevices(String channelName)` đang khai báo key `CacheKeys.device(#channelName, #deviceName)` nhưng tham số hàm chỉ có `channelName` (thiếu `deviceName`).
> - `DeviceService.createDevice(...)` đang gắn `@Cacheable(cacheNames = CacheNames.DEVICE_LIST, ...)` thay vì `@CacheEvict`.

---

## 9. Retry cho Kepware API *(Req 13)*

### Thành phần
- `KepwareRetryProperties` (`src/main/java/com/udc/demo/config/KepwareRetryProperties.java`)
- `KepwareHttpRetryStrategy` (`src/main/java/com/udc/demo/config/KepwareHttpRetryStrategy.java`)
- `RestClientConfig` (`src/main/java/com/udc/demo/config/RestClientConfig.java`)
- `KepwareConfigClient` (`src/main/java/com/udc/demo/config/KepwareConfigClient.java`)

### Cấu hình (`application.properties`)
```properties
kepware.connect-timeout-ms=5000
kepware.read-timeout-ms=10000

kepware.retry.enabled=true
kepware.retry.max-attempts=3
kepware.retry.delay-ms=1000
```

### Cách implement
- `RestClientConfig` gắn `@EnableConfigurationProperties(KepwareRetryProperties.class)` và inject `KepwareRetryProperties` vào `HttpClientBuilder`.
- Khi `retryProperties.isEnabled() == true`, gán `KepwareHttpRetryStrategy(maxAttempts, delayMs)` (`maxRetries = max(0, maxAttempts - 1)`, interval cố định `delayMs`).
- Quy tắc retry trong `KepwareHttpRetryStrategy`:
  - **Retry HTTP status:** `429`, `502`, `503`, `504`.
  - **Retry I/O exception:** chỉ với method idempotent (`GET`, `HEAD`, `OPTIONS`, `PUT`, `DELETE`) khi gặp `ConnectException` hoặc `SocketException`.
  - **Không retry:** `InterruptedIOException`, `UnknownHostException`, non-idempotent `POST` khi lỗi I/O, hoặc các lỗi client `400`, `401`, `403`, `404`.
- Toàn bộ lỗi HTTP sau cùng được `HandleError` bắt qua `.onStatus(HttpStatusCode::isError, handleError::handleError)` và ném `KepwareApiException`.

> **Lưu ý:** `kepware.connect-timeout-ms` và `kepware.read-timeout-ms` có khai báo trong `application.properties` nhưng chưa được cấu hình vào `HttpComponentsClientHttpRequestFactory` trong `RestClientConfig`.

---

## 10. Error Handling và Structured Logging *(Req 14)*

### Thành phần
- `RequestIdFilter` (`src/main/java/com/udc/demo/logging/RequestIdFilter.java`)
- `HandleError` (`src/main/java/com/udc/demo/exception/HandleError.java`)
- `KepwareApiException` (`src/main/java/com/udc/demo/exception/KepwareApiException.java`)
- `GlobalExceptionHandler` (`src/main/java/com/udc/demo/exception/GlobalExceptionHandler.java`)

### Cách implement
1. **Correlation ID & Access Log (`RequestIdFilter`, `@Order(Ordered.HIGHEST_PRECEDENCE)`):**
   - Đọc header `X-Request-ID` từ request; nếu không có thì sinh `UUID.randomUUID()`.
   - Đưa vào `MDC` key `requestId` và set lại header `X-Request-ID` trên response.
   - Trong `finally`, ghi structured log qua logger `HTTP_ACCESS` với các field: `event="http_request_completed"`, `request.id`, `http.method`, `http.path`, `http.status_code`, `duration_ms`, rồi dọn MDC.
2. **Kepware Error Translation (`HandleError` & `KepwareApiException`):**
   - Đọc body lỗi từ Kepware (cắt tối đa `4_000` ký tự), ghi structured log (`event="kepware_api_error"`, `http.method`, `http.uri`, `http.status_code`, `kepware.response_body`) và ném `KepwareApiException`.
3. **Unified Response (`GlobalExceptionHandler`):**
   - Trả về RFC 7807 `ProblemDetail` kèm các property `timestamp` và `requestId` (và `kepwareStatus`, `kepwareMethod` hoặc `fieldErrors` tùy loại lỗi):
     - `KepwareApiException` -> giữ nguyên 4xx từ Kepware; mọi 5xx từ Kepware map thành `502 Bad Gateway` với thông báo an toàn (`userSafeKepwareMessage`).
     - `ResourceAccessException` -> `502 Bad Gateway` (`Kepware is unavailable`).
     - `IllegalArgumentException`, `HttpMessageNotReadableException`, `MethodArgumentNotValidException` -> `400 Bad Request`.
     - `DataIntegrityViolationException` -> `409 Conflict`.
     - `ResponseStatusException` -> giữ nguyên status của exception.
     - `Exception` -> `500 Internal Server Error`.

---

## 11. Export dữ liệu ra file CSV *(Req 15)*

### Thành phần
- `SignalReadingExportController` (`src/main/java/com/udc/demo/controller/SignalReadingExportController.java`)
- `SignalReadingCsvExportService` (`src/main/java/com/udc/demo/service/SignalReadingCsvExportService.java`)
- `SignalReadingRepository` (`findExportBatch`)
- `SignalReadingExportRequest`, `SignalReadingExportRow`, `SignalReadingExportResult`

### Endpoint
- `POST /api/signal-readings/export/csv`
  - Consumes: `application/json`
  - Produces: `text/csv;charset=UTF-8`
  - Headers: `Content-Disposition: attachment; filename="..."`, `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`.

### Request Payload (`SignalReadingExportRequest`)
```json
{
  "fileName": "temperature_export.csv",
  "signalId": "11111111-1111-1111-1111-111111111111",
  "batchId": null,
  "publishMode": "CYCLE",
  "quality": "GOOD",
  "fromTime": "2026-12-01T00:00:00Z",
  "toTime": "2026-12-02T00:00:00Z",
  "filterExpression": "valueNumeric != null && valueNumeric > 80"
}
```

### Cách implement
- Trả về `StreamingResponseBody` để stream trực tiếp ra `OutputStream`, tránh tải toàn bộ `signal_reading` vào bộ nhớ.
- `SignalReadingCsvExportService.exportCsv(...)`:
  - Validate `fromTime < toTime` nếu cả hai cùng có giá trị.
  - Dùng **keyset pagination** (`sr.id > :lastId ORDER BY sr.id ASC`) với `BATCH_SIZE = 5_000` qua `SignalReadingRepository.findExportBatch(...)`.
  - Ghi UTF-8 BOM (`0xEF, 0xBB, 0xBF`) để Excel mở đúng tiếng Việt/UTF-8.
  - Sử dụng Apache Commons CSV (`CSVFormat.DEFAULT`, record separator `\r\n`) với 12 cột header cố định:
    ```csv
    ID,SIGNAL_ID,MESSAGE_ID,SOURCE_TIMESTAMP,RECEIVED_AT,VALUE_TEXT,VALUE_NUMERIC,QUALITY,MQTT_TOPIC,RAW_PAYLOAD,BATCH_ID,PUBLISH_MODE
    ```
  - Bảo vệ chống CSV formula injection qua `safeText(...)`: tiền tố dấu `'` cho các chuỗi bắt đầu bằng `=`, `+`, `-`, `@`.
  - Tổng hợp thống kê vào `SignalReadingExportResult(sourceRows, exportedRows, rejectedRows, appliedExpression)` và ghi log khi hoàn tất.

---

## 12. Dynamic MVEL Filter cho file CSV *(Req 16)*

### Thành phần
- `MvelSignalFilterService` (`src/main/java/com/udc/demo/service/MvelSignalFilterService.java`)
- `SignalReadingCsvExportService`
- `SignalReadingExportRequest`, `SignalReadingExportRow`

### Cách implement
Mỗi request export có thể truyền riêng một `filterExpression`:
1. **Compile 1 lần đầu request:** `compileExpression(filterExpression)`:
   - Giới hạn độ dài tối đa `2_000` ký tự.
   - Kiểm tra bảo mật bằng denylist (`validateExpressionSecurity`) chặn các từ khóa nguy hiểm như `runtime`, `processbuilder`, `classloader`, `getclass`, `class.forname`, `system.`, `java.io`, `java.nio`, `java.net`, `javax.`, `jakarta.`, `springframework`, `new `, `import `, `@java`, `exec(`, `for(`, `while(`.
   - Compile qua `MVEL.compileExpression(normalizedExpression, parserContext)` với `setStrongTyping(true)` và `setStrictTypeEnforcement(true)`.
2. **Biến đầu vào được khai báo trong `ParserContext` và bind từ `SignalReadingExportRow`:**
   - `id` (`Long`)
   - `signalId` (`UUID`)
   - `messageId` (`String`)
   - `sourceTimestamp` (`Instant`)
   - `receivedAt` (`Instant`)
   - `valueText` (`String`)
   - `valueNumeric` (`Double`)
   - `quality` (`String`)
   - `mqttTopic` (`String`)
   - `rawPayload` (`String`)
   - `batchId` (`UUID`)
   - `publishMode` (`String`)
3. **Evaluate cho từng dòng:** `MVEL.executeExpression(compiledExpression, variables)` bắt buộc phải trả về `Boolean`. Chỉ dòng trả về `true` mới được ghi ra CSV; thống kê `sourceRows`, `exportedRows`, `rejectedRows` được cập nhật tương ứng.

### Ví dụ expression hợp lệ
```text
valueNumeric != null && valueNumeric > 80 && quality == "GOOD"
```
```text
publishMode == "ON_CHANGE" && valueText != null && valueText.contains("ALARM")
```

---

## 13. Alert Rule CRUD với nhiều điều kiện *(Req 17)*

### Thành phần
- `AssetAlertRuleController` (`src/main/java/com/udc/demo/controller/AssetAlertRuleController.java`)
- `AlertRuleService` (`src/main/java/com/udc/demo/service/alert/AlertRuleService.java`)
- `AlertRuleEntity`, `AlertConditionEntity`
- `AlertRuleRepository`
- DTOs: `AlertRuleRequest`, `AlertRuleResponse`, `AlertConditionRequest`, `AlertConditionResponse`
- Enums: `AlertConditionLogic` (`ALL`, `ANY`), `AlertConditionOperator`, `AlertSeverity` (`INFO`, `WARNING`, `CRITICAL`)

### Endpoints (`/api/alert-rules`)
- `POST /api/alert-rules` — Tạo mới rule kèm danh sách nhiều conditions (HTTP 201).
- `PUT /api/alert-rules/{ruleId}` — Cập nhật rule và thay thế toàn bộ conditions trong cùng transaction.
- `DELETE /api/alert-rules/{ruleId}` — Xóa rule (HTTP 204).
- `GET /api/alert-rules/{ruleId}` — Lấy chi tiết rule kèm conditions.
- *(Ghi chú: `AlertRuleService.getAll()` đã được cài đặt ở tầng service nhưng chưa có endpoint `GET /api/alert-rules` trên controller).*

### Toán tử được hỗ trợ (`AlertConditionOperator`)
`EQ`, `NE`, `GT`, `GTE`, `LT`, `LTE`, `BETWEEN`, `CONTAINS`, `STARTS_WITH`, `ENDS_WITH`, `IS_NULL`, `IS_NOT_NULL`.

### Cách implement
`AlertRuleService` thực hiện validate và lưu đồng bộ rule + conditions trong cùng `@Transactional`:
- Tải toàn bộ `SignalMasterEntity` theo tập `signalId` trong `conditions` và báo lỗi nếu có signal không tồn tại.
- Kiểm tra không trùng `conditionOrder`.
- Kiểm tra ràng buộc theo toán tử:
  - Các toán tử khác `IS_NULL` / `IS_NOT_NULL` bắt buộc có `comparisonValue`.
  - `BETWEEN` bắt buộc có `secondComparisonValue`.
  - `GT`, `GTE`, `LT`, `LTE`, `BETWEEN` bắt buộc giá trị so sánh parse được sang `Double`.

---

## 14. Evaluate Business Rules bằng MVEL *(Req 18)*

### Thành phần
- `AlertEvaluationService` (`src/main/java/com/udc/demo/service/alert/AlertEvaluationService.java`)
- `AlertConditionMvelService` (`src/main/java/com/udc/demo/service/alert/AlertConditionMvelService.java`)
- `ConditionEvaluationResult` (`src/main/java/com/udc/demo/dto/alert/ConditionEvaluationResult.java`)

### Cách implement
1. Khi `TelemetryPersistenceService.saveTags(...)` lưu xong một `SignalReadingEntity`, hệ thống gọi `alertEvaluationService.evaluate(signalId)`.
2. `AlertEvaluationService` tìm tất cả rule đang bật (`enabled = true`) có chứa condition gắn với `triggerSignalId` qua `AlertRuleRepository.findDistinctByEnabledTrueAndConditionsSignalId(triggerSignalId)`.
3. Với mỗi `AlertConditionEntity` của rule:
   - Lấy bản ghi mới nhất từ DB qua `SignalReadingRepository.findFirstBySignal_IdOrderBySourceTimestampDesc(signalId)`.
   - Gọi `AlertConditionMvelService.evaluate(condition, latestReading)` để build và chạy biểu thức MVEL tương ứng với `AlertConditionOperator` (dùng các biến `valueNumeric`, `valueText`, `comparisonNumeric`, `secondComparisonNumeric`, `comparisonText`).
4. Tổng hợp kết quả toàn rule theo `conditionLogic`:
   - `ALL` -> toán tử `&&`
   - `ANY` -> toán tử `||`
5. Nếu `overallMatched == true`, kiểm tra `isInCooldown(rule)` bằng `AlertRepository.findFirstByRuleIdOrderByTriggeredAtDesc(rule.getId())` so với `cooldownSeconds`.
6. Nếu không nằm trong thời gian cooldown, tạo `AlertEntity` với `expressionSummary` và `signalValuesJson` rồi lưu qua `AlertRepository.save(alert)`.

---

## 15. Lưu trữ và quản lý Alert trên PostgreSQL *(Req 17)*

### Thành phần
- `AlertController` (`src/main/java/com/udc/demo/controller/AlertController.java`)
- `AlertService` (`src/main/java/com/udc/demo/service/alert/AlertService.java`)
- `AlertEntity` (`src/main/java/com/udc/demo/entity/AlertEntity.java`)
- `AlertRepository` (`src/main/java/com/udc/demo/repository/alert/AlertRepository.java`)
- `AlertActionRequest`, `AlertResponse`, `AlertStatus` (`OPEN`, `ACKNOWLEDGED`, `RESOLVED`)

### Endpoints (`/api/alerts`)
- `GET /api/alerts` (hoặc `GET /api/alerts?status=OPEN|ACKNOWLEDGED|RESOLVED`) — Danh sách alert sắp xếp giảm dần theo `triggeredAt`.
- `GET /api/alerts/{alertId}` — Chi tiết alert.
- `PUT /api/alerts/{alertId}/acknowledge` — Chuyển trạng thái sang `ACKNOWLEDGED` (chặn nếu đã `RESOLVED`), ghi `acknowledgedAt`, `acknowledgedBy`.
- `PUT /api/alerts/{alertId}/resolve` — Chuyển trạng thái sang `RESOLVED`, ghi `resolvedAt`, `resolvedBy`.

> **Lưu ý / Khoảng trống trong code hiện tại:**
> 1. Hệ thống hiện chỉ lưu alert vào **PostgreSQL** (`alert` table), chưa tích hợp InfluxDB.
> 2. Trong `AlertEntity`, cột `asset_code` khai báo `nullable = false`, nhưng `AlertEvaluationService.evaluateRule(...)` hiện chưa gọi `alert.setAssetCode(...)` trước khi `alertRepository.save(alert)`.
> 3. Các bảng `alert_rule`, `alert_condition`, `alert` chưa có Flyway SQL migration (`V1`–`V5` chỉ tạo `device_master`, `signal_master`, `signal_reading`, `channel_master`, `signal_group_master`), hiện đang phụ thuộc `spring.jpa.hibernate.ddl-auto=update`.

---

## 16. Luồng tổng thể (End-to-End Flow)

```text
1. Provisioning:
   POST /api/channels
     -> POST /api/assets (hoặc /devices)
     -> POST /api/channels/{ch}/devices/{dev}/signals (hoặc tag_groups)
     -> POST /api/iot-gateway/mqtt-clients/(cycle|onchange) + /iot-items

2. Telemetry & Alerting:
   Kepware IoT Gateway publish MQTT (iotgateway/cycle | iotgateway/onchange)
     -> MqttInboundConfig -> MqttMessageHandler
     -> KepwareTelemetryService -> TelemetryPersistenceService
     -> Lưu SignalReadingEntity (PostgreSQL: signal_reading)
     -> AlertEvaluationService -> AlertConditionMvelService (MVEL)
     -> Lưu AlertEntity (PostgreSQL: alert)

3. OPC-UA Control:
   GET/POST /api/opcua/(read|write) hoặc PUT/GET /api/assets/{assetCode}/opcua/enabled
     -> OpcUaClientService (Eclipse Milo) -> Kepware OPC-UA Server

4. CSV Export & Dynamic Filter:
   POST /api/signal-readings/export/csv (kèm filterExpression)
     -> SignalReadingCsvExportService (keyset batch 5,000 rows)
     -> MvelSignalFilterService (compile & filter từng row)
     -> Stream CSV về client
```

---

## Tổng kết những điểm khác biệt so với tài liệu PDF cũ

Khi đối chiếu tài liệu PDF cũ với source code thực tế hiện tại, các điểm sai lệch sau đã được cập nhật cho khớp code:

1. **Class đã bị xóa trong quá trình dọn dẹp code:** `UpdateChannelRequest`, `UpdateDeviceRequest` (gộp về `UpdateKepwareResourceRequest`), `LatestSignalValueService` / `LatestSignalValue` (chưa từng được đọc lại, đã gỡ khỏi `TelemetryPersistenceService`), `AlertMvelContext`, `MqttPublishMode`.
2. **Tên class/DTO chính xác theo code:** `CreateMqttIotItemRequest` (PDF cũ ghi `CreateMqttIoItemRequest`), `RestServerService` (README cũ ghi `RestServersService`), `SignalGroupRequest` (không có `CreateSignalGroupRequest`).
3. **Channel & Device API client:** `ChannelService` và `DeviceService` gọi trực tiếp `RestClient` (`kepwareRestClient`), không đi qua `KepwareConfigClient` (chỉ `MqttClientService` và `RestServerService` dùng `KepwareConfigClient`).
4. **DeviceEntity & SignalMasterEntity fields:** Bảng `device_master` không có `assetCode`, `connectionProperties`, `externalResourcePath` như minh họa trong PDF; mã asset được map vào `DeviceEntity.name` (`device_name`).
5. **OPC-UA & Asset Enable:** `OpcUaController` không dùng `KepwareTagValue`; `AssetOpcUaController` nhận `nodeId` từ request/query param thay vì tự suy luận từ DB.
6. **CSV Export & MVEL Filter:** Endpoint thực tế là `POST /api/signal-readings/export/csv` (không phải `/api/export/signals`); batch size là `5_000` (không phải `1_000`); header CSV có 12 cột (`ID,...,PUBLISH_MODE`); biến MVEL dùng `valueNumeric`, `valueText`, `signalId`, `publishMode`, v.v. (không có `assetCode`, `signalCode`, `value`).
7. **Alert Evaluation & Storage:** `AlertRuleEntity` không gắn trực tiếp trường `asset` hay `status`, mà gắn tới các signal qua `AlertConditionEntity`; `AlertEvaluationService` lấy reading mới nhất trực tiếp từ `SignalReadingRepository` thay vì cache in-memory.
8. **Ghi nhận trung thực các khoảng trống code:** Đã ghi rõ các bug/hạn chế đang tồn tại trong code (`SignalService.createSignal` bỏ qua `groupName`, `@CacheEvict` chưa gắn và lỗi key `#deviceName` ở `DeviceService`, timeout chưa bind vào `RestClientConfig`, `AlertEntity.assetCode` chưa được set khi trigger alert, thiếu Flyway migration cho bảng `alert*`).
