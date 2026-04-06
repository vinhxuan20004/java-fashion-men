package com.fashionstore.repository;

import com.fashionstore.model.Setting;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SettingRepository extends MongoRepository<Setting, String> {
    Optional<Setting> findByKey(String key);
    List<Setting> findByGroup(String group);
}
