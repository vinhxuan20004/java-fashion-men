package com.fashionstore.service;

import com.fashionstore.model.Setting;
import java.util.List;

public interface SettingService {
    List<Setting> getAll();
    List<Setting> getByGroup(String group);
    Setting getByKey(String key);
    Setting updateOrCreate(Setting setting);
    void updateBulk(List<Setting> settings);
}
