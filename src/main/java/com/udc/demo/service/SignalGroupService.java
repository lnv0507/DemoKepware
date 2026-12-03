package com.udc.demo.service;

import com.udc.demo.dto.CreateSignalRequest;
import com.udc.demo.dto.SignalGroupRequest;
import com.udc.demo.entity.DeviceEntity;
import com.udc.demo.entity.SignalGroupEntity;
import com.udc.demo.repository.DeviceRepository;
import com.udc.demo.repository.SignalGroupRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SignalGroupService {

    private final DeviceRepository deviceRepository;

    private final SignalGroupRepository signalGroupRepository;

    private final SignalService signalService;

    @Transactional
    public SignalGroupEntity createGroup(
            String channelName,
            String deviceName,
            SignalGroupRequest request)
            throws Exception {

        DeviceEntity device =
                deviceRepository
                        .findByChannelNameAndName(
                                channelName,
                                deviceName)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Device not found"));

        SignalGroupEntity group =
                new SignalGroupEntity();

        group.setDevice(device);

        group.setGroupName(
                request.getGroupName());

        group.setDescription(
                request.getDescription());

        group =
                signalGroupRepository.save(
                        group);

        if (request.getSignals() != null) {

            for (CreateSignalRequest signal :
                    request.getSignals()) {

                signalService.createSignalAndMaster(
                        device,
                        signal);
            }
        }

        return group;
    }

    @Transactional(readOnly = true)
    public List<SignalGroupEntity> getGroups(
            String channelName,
            String deviceName) {

        DeviceEntity device =
                deviceRepository
                        .findByChannelNameAndName(
                                channelName,
                                deviceName)
                        .orElseThrow();

        return signalGroupRepository
                .findByDeviceId(
                        device.getId());
    }

    @Transactional
    public SignalGroupEntity updateGroup(
            String channelName,
            String deviceName,
            String groupName,
            SignalGroupRequest request) {

        DeviceEntity device =
                deviceRepository
                        .findByChannelNameAndName(
                                channelName,
                                deviceName)
                        .orElseThrow();

        SignalGroupEntity group =
                signalGroupRepository
                        .findByDeviceIdAndGroupName(
                                device.getId(),
                                groupName)
                        .orElseThrow();

        group.setDescription(
                request.getDescription());

        return signalGroupRepository.save(
                group);
    }

    @Transactional
    public void deleteGroup(
            String channelName,
            String deviceName,
            String groupName) {

        DeviceEntity device =
                deviceRepository
                        .findByChannelNameAndName(
                                channelName,
                                deviceName)
                        .orElseThrow();

        SignalGroupEntity group =
                signalGroupRepository
                        .findByDeviceIdAndGroupName(
                                device.getId(),
                                groupName)
                        .orElseThrow();

        signalGroupRepository.delete(
                group);
    }
}