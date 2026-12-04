package com.udc.demo.service;

import lombok.RequiredArgsConstructor;
import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.nodes.UaVariableNode;
import org.eclipse.milo.opcua.stack.core.UaException;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OpcUaClientService {

    private final OpcUaClient opcUaClient;

    public Object readTag(String nodeIdText) throws UaException {

        UaVariableNode variableNode =
                getVariableNode(nodeIdText);

        DataValue dataValue =
                variableNode.readValue();

        validateReadResult(nodeIdText, dataValue);

        return dataValue.getValue().getValue();
    }

    public Object writeTag(
            String nodeIdText,
            Object rawValue,
            String dataType) throws UaException {

        if (rawValue == null) {
            throw new IllegalArgumentException(
                    "value is required");
        }

        Object convertedValue =
                convertValue(rawValue, dataType);

        UaVariableNode variableNode =
                getVariableNode(nodeIdText);

        variableNode.writeValue(
                DataValue.valueOnly(
                        new Variant(convertedValue)));

        /*
         * Read-back để xác nhận giá trị Kepware thực sự nhận.
         * Không gọi lại connect().
         */
        DataValue readBack =
                variableNode.readValue();

        validateReadResult(nodeIdText, readBack);

        return readBack.getValue().getValue();
    }

    public boolean readBooleanTag(
            String nodeIdText) throws UaException {

        return toBoolean(readTag(nodeIdText));
    }

    public boolean writeBooleanTag(
            String nodeIdText,
            boolean requestedValue) throws UaException {

        Object readBack =
                writeTag(
                        nodeIdText,
                        requestedValue,
                        "BOOLEAN");

        return toBoolean(readBack);
    }

    private UaVariableNode getVariableNode(
            String nodeIdText) throws UaException {

        validateNodeId(nodeIdText);

        /*
         * Với Milo 1.1.6, connect() trả OpcUaClient,
         * không gọi .get().
         */
        opcUaClient.connect();

        NodeId nodeId;

        try {
            nodeId = NodeId.parse(nodeIdText);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(
                    "Invalid OPC UA NodeId: "
                            + nodeIdText,
                    exception);
        }

        return opcUaClient
                .getAddressSpace()
                .getVariableNode(nodeId);
    }

    private void validateReadResult(
            String nodeId,
            DataValue dataValue) {

        if (dataValue == null) {
            throw new IllegalStateException(
                    "OPC UA read returned no DataValue. nodeId="
                            + nodeId);
        }

        if (dataValue.getStatusCode() != null
                && !dataValue.getStatusCode().isGood()) {

            throw new IllegalStateException(
                    "OPC UA read failed. nodeId="
                            + nodeId
                            + ", status="
                            + dataValue.getStatusCode());
        }

        if (dataValue.getValue() == null) {
            throw new IllegalStateException(
                    "OPC UA read returned no Variant. nodeId="
                            + nodeId);
        }
    }

    private Object convertValue(
            Object value,
            String dataType) {

        if (dataType == null
                || dataType.isBlank()) {

            /*
             * Giữ nguyên Java type do Jackson tạo.
             * Chỉ phù hợp khi type đó khớp OPC UA tag type.
             */
            return value;
        }

        String normalized =
                dataType.trim().toUpperCase();

        return switch (normalized) {

            case "BOOLEAN" ->
                    toBoolean(value);

            case "WORD", "UINT16" ->
                    Unsigned.ushort(
                            toNumber(
                                    value,
                                    normalized)
                                    .intValue());
            case "INT16", "SHORT" ->
                    toNumber(value, normalized)
                            .shortValue();

            case "INT32", "INTEGER", "INT" ->
                    toNumber(value, normalized)
                            .intValue();

            case "INT64", "LONG" ->
                    toNumber(value, normalized)
                            .longValue();

            case "FLOAT" ->
                    toNumber(value, normalized)
                            .floatValue();

            case "DOUBLE" ->
                    toNumber(value, normalized)
                            .doubleValue();

            case "STRING" ->
                    String.valueOf(value);

            default ->
                    throw new IllegalArgumentException(
                            "Unsupported OPC UA dataType: "
                                    + dataType);
        };
    }

    private Number toNumber(
            Object value,
            String dataType) {

        if (value instanceof Number number) {
            return number;
        }

        try {
            return Double.parseDouble(
                    String.valueOf(value));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Value must be numeric for "
                            + dataType
                            + ": "
                            + value,
                    exception);
        }
    }

    private boolean toBoolean(Object value) {

        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }

        if (value instanceof Number number) {
            return number.intValue() != 0;
        }

        String text =
                String.valueOf(value).trim();

        if ("true".equalsIgnoreCase(text)
                || "1".equals(text)) {
            return true;
        }

        if ("false".equalsIgnoreCase(text)
                || "0".equals(text)) {
            return false;
        }

        throw new IllegalArgumentException(
                "Value cannot be converted to Boolean: "
                        + value);
    }

    private void validateNodeId(String nodeIdText) {

        if (nodeIdText == null
                || nodeIdText.isBlank()) {
            throw new IllegalArgumentException(
                    "nodeId is required");
        }
    }
}