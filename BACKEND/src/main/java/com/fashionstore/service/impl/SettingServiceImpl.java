package com.fashionstore.service.impl;

import com.fashionstore.model.Setting;
import com.fashionstore.repository.SettingRepository;
import com.fashionstore.service.SettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SettingServiceImpl implements SettingService {
    private final SettingRepository settingRepository;

    @Override
    public List<Setting> getAll() {
        return settingRepository.findAll();
    }

    @Override
    public List<Setting> getByGroup(String group) {
        return settingRepository.findByGroup(group);
    }

    @Override
    public Setting getByKey(String key) {
        return settingRepository.findByKey(key).orElse(null);
    }

    @Override
    public Setting updateOrCreate(Setting setting) {
        return settingRepository.findByKey(setting.getKey())
                .map(existing -> {
                    existing.setValue(setting.getValue());
                    existing.setGroup(setting.getGroup());
                    existing.setDescription(setting.getDescription());
                    existing.setUpdatedAt(LocalDateTime.now());
                    return settingRepository.save(existing);
                })
                .orElseGet(() -> {
                    setting.setCreatedAt(LocalDateTime.now());
                    setting.setUpdatedAt(LocalDateTime.now());
                    return settingRepository.save(setting);
                });
    }

    @Override
    public void updateBulk(List<Setting> settings) {
        for (Setting s : settings) {
            updateOrCreate(s);
        }
    }
}
